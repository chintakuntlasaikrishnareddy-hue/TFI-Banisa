package main

import (
	"encoding/json"
	"io"
	"net/http"
	"strings"
	"testing"
)

type fakeTransport func(*http.Request) (*http.Response, error)

func (f fakeTransport) RoundTrip(r *http.Request) (*http.Response, error) { return f(r) }
func TestDelivery(t *testing.T) {
	sid := "AC" + strings.Repeat("0", 32)
	t.Setenv("TWILIO_ACCOUNT_SID", sid)
	t.Setenv("TWILIO_AUTH_TOKEN", "test")
	t.Setenv("TWILIO_FROM", "+12025550101")
	t.Setenv("MAIL_FROM", "test@example.org")
	t.Setenv("RESEND_API_KEY", "stub")
	status := 202
	client := http.Client{Transport: fakeTransport(func(r *http.Request) (*http.Response, error) {
		switch r.URL.Host {
		case "api.twilio.com":
			user, pw, _ := r.BasicAuth()
			if user != sid || pw != "test" || r.FormValue("To") != "+12025550102" || !strings.Contains(r.FormValue("Body"), "001234") {
				t.Fatal("SMS")
			}
		case "api.resend.com":
			var body struct {
				To   []string
				Text string
			}
			if json.NewDecoder(r.Body).Decode(&body) != nil || len(body.To) != 1 || body.To[0] != "me@example.org" || body.Text == "" || r.Header.Get("Authorization") != "Bearer stub" {
				t.Fatal("email")
			}
		default:
			t.Fatal("unexpected host")
		}
		return &http.Response{StatusCode: status, Body: io.NopCloser(strings.NewReader(""))}, nil
	})}
	for _, m := range []Message{{"+12025550102", "register", "001234"}, {"me@example.org", "recover", "001234"}, {"me@example.org", "password-changed", ""}, {"me@example.org", "suspicious-login", ""}, {"me@example.org", "new-device", ""}} {
		if directSend(&client, m) != nil {
			t.Fatal(m.Event)
		}
	}
	status = 429
	if directSend(&client, Message{"me@example.org", "register", "001234"}) == nil {
		t.Fatal("accepted failure")
	}
	t.Setenv("RESEND_API_KEY", "")
	if _, err := providerRequest(Message{"me@example.org", "register", "001234"}); err == nil {
		t.Fatal("missing key")
	}
}
