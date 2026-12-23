package main

import (
	"bytes"
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha256"
	"database/sql"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"log"
	"math/big"
	"net/http"
	"net/url"
	"os"
	"regexp"
	"strings"
	"time"
	"unicode"
	"unicode/utf8"

	_ "github.com/lib/pq"
	"golang.org/x/crypto/argon2"
)

type Request struct{ Action, ID, Password, Device, Code, Token, Email string }
type Account struct {
	Salt, Hash                     []byte
	Email, Pending, Purpose, Proof string
	Sent, Expiry, Blocked          int64
	Tries, Failures                int
	Sessions                       map[string]int64
	Devices                        map[string]bool
}
type Message struct{ To, Event, Code string }
type Reply struct{ Status, Token string }
type Service struct {
	DB      *sql.DB
	key     []byte
	deliver func(Message) error
	now     func() int64
}

var email = regexp.MustCompile("^[a-z0-9._%+-]+@[a-z0-9.-]+[.][a-z]{2,}$")
var phone = regexp.MustCompile("^[+][1-9][0-9]{7,14}$")

func random(n int) []byte {
	b := make([]byte, n)
	if _, err := rand.Read(b); err != nil {
		panic(err)
	}
	return b
}
func (s Service) tag(parts ...string) string {
	m := hmac.New(sha256.New, s.key)
	for _, v := range parts {
		fmt.Fprintf(m, "%d:%s", len(v), v)
	}
	return hex.EncodeToString(m.Sum(nil))
}
func derive(p string, salt []byte) []byte { return argon2.IDKey([]byte(p), salt, 2, 19456, 1, 32) }
func strong(p string) bool {
	var upper, lower, digit bool
	symbols := 0
	for _, c := range p {
		switch {
		case unicode.IsUpper(c):
			upper = true
		case unicode.IsLower(c):
			lower = true
		case unicode.IsDigit(c):
			digit = true
		case c >= 33 && c <= 126:
			symbols++
		}
	}
	return utf8.RuneCountInString(p) >= 8 && utf8.RuneCountInString(p) <= 256 && upper && lower && digit && symbols >= 2
}
func (s Service) apply(a *Account, r Request) (Reply, Message) {
	now := s.now()
	bad := Reply{"denied", ""}
	ok := Reply{"ok", ""}
	var msg Message
	for k, t := range a.Sessions {
		if t <= now {
			delete(a.Sessions, k)
		}
	}
	session := s.tag("session", r.Token)
	auth := r.Token != "" && a.Sessions[session] > now
	if r.Action == "session" || r.Action == "logout-all" {
		if !auth {
			return bad, msg
		}
		if r.Action == "logout-all" {
			a.Sessions = nil
		}
		return ok, msg
	}
	if strings.HasPrefix(r.Action, "send-") {
		purpose := strings.TrimPrefix(r.Action, "send-")
		dest := r.ID
		if a.Sent != 0 && now-a.Sent < 30 {
			return Reply{"cooldown", ""}, msg
		}
		switch purpose {
		case "register":
			if a.Hash != nil {
				return ok, msg
			}
		case "recover":
			if a.Hash == nil {
				return ok, msg
			}
		case "link":
			if !auth || !phone.MatchString(r.ID) || !email.MatchString(r.Email) || len(r.Email) > 254 {
				return bad, msg
			}
			dest = r.Email
		default:
			return bad, msg
		}
		n, err := rand.Int(rand.Reader, big.NewInt(1000000))
		if err != nil {
			return bad, msg
		}
		code := fmt.Sprintf("%06d", n.Int64())
		a.Proof = s.tag("otp", r.ID, purpose, dest, code)
		a.Purpose = purpose
		a.Pending = dest
		a.Sent = now
		a.Expiry = now + 300
		a.Tries = 0
		return ok, Message{dest, purpose, code}
	}
	switch r.Action {
	case "register", "recover", "link":
		if r.Action == "link" && (!auth || a.Pending != r.Email) {
			return bad, msg
		}
		if a.Proof == "" || a.Purpose != r.Action || now >= a.Expiry || a.Tries >= 5 {
			return bad, msg
		}
		a.Tries++
		if len(r.Code) != 6 || !hmac.Equal([]byte(a.Proof), []byte(s.tag("otp", r.ID, r.Action, a.Pending, r.Code))) {
			return bad, msg
		}
		if r.Action != "link" && !strong(r.Password) {
			return Reply{"password", ""}, msg
		}
		a.Proof = ""
		a.Expiry = 0
		if r.Action == "link" {
			a.Email = a.Pending
			return ok, Message{a.Email, "email-linked", ""}
		}
		if r.Action == "register" && a.Hash != nil {
			return bad, msg
		}
		if email.MatchString(r.ID) {
			a.Email = r.ID
		}
		a.Salt = random(16)
		a.Hash = derive(r.Password, a.Salt)
		a.Sessions = nil
		if r.Action == "recover" {
			a.Devices = nil
			msg = Message{a.Email, "password-changed", ""}
		}
	case "login":
		if now < a.Blocked {
			return bad, msg
		}
		if a.Hash == nil || !hmac.Equal(a.Hash, derive(r.Password, a.Salt)) {
			a.Failures++
			if a.Failures >= 5 {
				a.Failures = 0
				a.Blocked = now + 300
				msg = Message{a.Email, "suspicious-login", ""}
			}
			return bad, msg
		}
	default:
		return bad, msg
	}
	a.Blocked = 0
	a.Failures = 0
	if a.Devices == nil {
		a.Devices = map[string]bool{}
	}
	device := s.tag("device", r.Device)
	if !a.Devices[device] && msg.Event == "" {
		msg = Message{a.Email, "new-device", ""}
	}
	a.Devices[device] = true
	if a.Sessions == nil {
		a.Sessions = map[string]int64{}
	}
	token := hex.EncodeToString(random(32))
	a.Sessions[s.tag("session", token)] = now + 86400
	return Reply{"ok", token}, msg
}

const schema = "CREATE TABLE IF NOT EXISTS tfi_accounts (account text PRIMARY KEY, state jsonb NOT NULL)"

func (s Service) ServeHTTP(w http.ResponseWriter, req *http.Request) {
	w.Header().Set("Cache-Control", "no-store")
	w.Header().Set("Content-Type", "application/json")
	fail := func() { http.Error(w, "unavailable", 503) }
	var r Request
	if req.Method != "POST" || req.URL.Path != "/auth" || json.NewDecoder(http.MaxBytesReader(w, req.Body, 4096)).Decode(&r) != nil {
		http.Error(w, "invalid", 400)
		return
	}
	r.ID = strings.ToLower(strings.TrimSpace(r.ID))
	r.Email = strings.ToLower(strings.TrimSpace(r.Email))
	if len(r.ID) > 254 || (!phone.MatchString(r.ID) && !email.MatchString(r.ID)) || len(r.Device) < 12 || len(r.Device) > 128 {
		http.Error(w, "invalid", 400)
		return
	}
	if os.Getenv("DELIVERY_MODE") == "email" && phone.MatchString(r.ID) {
		http.Error(w, "SMS disabled", 400)
		return
	}
	key := s.tag("id", r.ID)
	tx, err := s.DB.BeginTx(req.Context(), nil)
	if err != nil {
		fail()
		return
	}
	defer tx.Rollback()
	if _, err = tx.Exec("SELECT pg_advisory_xact_lock(hashtextextended($1,0))", key); err != nil {
		fail()
		return
	}
	var raw []byte
	var state Account
	err = tx.QueryRow("SELECT state FROM tfi_accounts WHERE account=$1", key).Scan(&raw)
	if err != nil && err != sql.ErrNoRows || err == nil && json.Unmarshal(raw, &state) != nil {
		fail()
		return
	}
	reply, msg := s.apply(&state, r)
	if state.Hash != nil || state.Proof != "" {
		b, _ := json.Marshal(state)
		if _, err = tx.Exec("INSERT INTO tfi_accounts VALUES ($1,$2) ON CONFLICT(account) DO UPDATE SET state=excluded.state", key, string(b)); err != nil {
			fail()
			return
		}
	}
	if msg.Code != "" && s.deliver(msg) != nil {
		fail()
		return
	}
	if tx.Commit() != nil {
		fail()
		return
	}
	if msg.To != "" && msg.Code == "" && s.deliver(msg) != nil {
		log.Print("security notification delivery failed")
	}
	json.NewEncoder(w).Encode(reply)
}
func main() {
	endpoint := os.Getenv("DELIVERY_URL")
	bearer := os.Getenv("DELIVERY_TOKEN")
	key := os.Getenv("OTP_SECRET")
	u, err := url.Parse(endpoint)
	emailOnly := os.Getenv("DELIVERY_MODE") == "email"
	direct := emailOnly || os.Getenv("DELIVERY_MODE") == "direct"
	valid := err == nil && u.Scheme == "https" && u.Host != "" && bearer != ""
	if direct {
		valid = os.Getenv("RESEND_API_KEY") != "" && os.Getenv("MAIL_FROM") != "" && (emailOnly || sidPattern.MatchString(os.Getenv("TWILIO_ACCOUNT_SID")) && os.Getenv("TWILIO_AUTH_TOKEN") != "" && os.Getenv("TWILIO_FROM") != "")
	}
	if !valid || len(key) < 32 || os.Getenv("DATABASE_URL") == "" {
		log.Fatal("configure database, HTTPS delivery and secrets")
	}
	db, err := sql.Open("postgres", os.Getenv("DATABASE_URL"))
	if err != nil {
		log.Fatal("database config")
	}
	db.SetMaxOpenConns(6)
	if _, err = db.Exec(schema); err != nil {
		log.Fatal("database setup")
	}
	client := http.Client{Timeout: 8 * time.Second, CheckRedirect: func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse }}
	deliver := func(m Message) error {
		if direct {
			return directSend(&client, m)
		}
		b, _ := json.Marshal(m)
		r, err := http.NewRequest("POST", endpoint, bytes.NewReader(b))
		if err != nil {
			return err
		}
		r.Header.Set("Authorization", "Bearer "+bearer)
		r.Header.Set("Content-Type", "application/json")
		resp, err := client.Do(r)
		if err != nil {
			return err
		}
		defer resp.Body.Close()
		if resp.StatusCode/100 != 2 {
			return fmt.Errorf("delivery rejected")
		}
		return nil
	}
	srv := http.Server{Addr: "127.0.0.1:8080", Handler: Service{db, []byte(key), deliver, func() int64 { return time.Now().Unix() }}, ReadTimeout: 10 * time.Second, WriteTimeout: 25 * time.Second}
	log.Fatal(srv.ListenAndServe())
}
