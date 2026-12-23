package main

import (
	"bytes"
	"database/sql"
	"encoding/json"
	"fmt"
	"net/http/httptest"
	"os"
	"testing"
)

func TestRules(t *testing.T) {
	now := int64(1234)
	s := Service{key: random(32), now: func() int64 { return now }}
	a := Account{}
	r := Request{ID: "viewer@example.invalid", Action: "send-register", Device: "device123456", Password: "TestOnly1!!"}
	_, m := s.apply(&a, r)
	if len(m.Code) != 6 {
		t.Fatal()
	}
	now += 29
	if x, _ := s.apply(&a, r); x.Status != "cooldown" {
		t.Fatal()
	}
	now++
	_, m = s.apply(&a, r)
	r.Code = m.Code
	r.Action = "register"
	now += 300
	if x, _ := s.apply(&a, r); x.Status != "denied" {
		t.Fatal("expiry")
	}
	r.Action = "send-register"
	_, m = s.apply(&a, r)
	r.Action = "register"
	r.Code = m.Code
	x, _ := s.apply(&a, r)
	if x.Token == "" {
		t.Fatal("register")
	}
	if x, _ := s.apply(&a, r); x.Token != "" {
		t.Fatal("replay")
	}
	r.Action = "login"
	r.Device = "device654321"
	y, m := s.apply(&a, r)
	if m.Event != "new-device" || y.Token == "" {
		t.Fatal()
	}
	r.Token = x.Token
	r.Action = "logout-all"
	s.apply(&a, r)
	r.Token = y.Token
	r.Action = "session"
	if x, _ := s.apply(&a, r); x.Status != "denied" {
		t.Fatal("revocation")
	}
	r.Action = "login"
	r.Password = "incorrect"
	for i := 0; i < 5; i++ {
		_, m = s.apply(&a, r)
	}
	if m.Event != "suspicious-login" {
		t.Fatal()
	}
}
func TestPostgres(t *testing.T) {
	dsn := os.Getenv("TEST_DATABASE_URL")
	if dsn == "" {
		t.Skip("set test database")
	}
	db, err := sql.Open("postgres", dsn)
	if err != nil {
		t.Fatal(err)
	}
	defer db.Close()
	if _, err = db.Exec(schema); err != nil {
		t.Fatal(err)
	}
	now := int64(10000)
	var last Message
	s := Service{db, random(32), func(m Message) error { last = m; return nil }, func() int64 { return now }}
	r := Request{ID: "+12025550123", Device: "testdevice999", Password: "TestPass1!!"}
	call := func(action, status string) Reply {
		r.Action = action
		b, _ := json.Marshal(r)
		w := httptest.NewRecorder()
		s.ServeHTTP(w, httptest.NewRequest("POST", "/auth", bytes.NewReader(b)))
		var x Reply
		json.Unmarshal(w.Body.Bytes(), &x)
		if x.Status != status {
			t.Fatal(action, w.Code, x.Status)
		}
		return x
	}
	call("send-register", "ok")
	code := last.Code
	r.Code = "invalid"
	call("register", "denied")
	r.Code = code
	r.Token = call("register", "ok").Token
	call("session", "ok")
	now += 31
	r.Email = "verified@example.invalid"
	call("send-link", "ok")
	r.Code = last.Code
	call("link", "ok")
	now += 31
	call("send-recover", "ok")
	r.Code = last.Code
	r.Password = "Change2!!"
	call("recover", "ok")
	if last.Event != "password-changed" || last.To != r.Email {
		t.Fatal(fmt.Sprint("notification ", last.Event))
	}
	call("session", "denied")
	call("login", "ok")
}
