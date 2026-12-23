package main

import (
	"bytes"
	"encoding/json"
	"errors"
	"net/http"
	"net/url"
	"os"
	"regexp"
	"strings"
)

var sidPattern = regexp.MustCompile("^AC[0-9a-fA-F]{32}$")
var rejected = errors.New("delivery rejected")

func providerRequest(m Message) (*http.Request, error) {
	body := map[string]string{
		"new-device":       "A new device signed in to your TFI Banisa account.",
		"password-changed": "Your TFI Banisa password was changed.",
		"suspicious-login": "Multiple failed sign-in attempts were detected on your TFI Banisa account.",
		"email-linked":     "This email is now verified for TFI Banisa security alerts.",
	}[m.Event]
	subject := "TFI Banisa security alert"
	if m.Code != "" {
		subject = "TFI Banisa verification code"
		body = "Your TFI Banisa code is " + m.Code + ". It expires in 5 minutes. Never share this code."
	} else if body == "" {
		return nil, rejected
	} else {
		body += " If this wasn't you, reset your password and sign out of all devices."
	}
	if phone.MatchString(m.To) {
		sid, token, from := os.Getenv("TWILIO_ACCOUNT_SID"), os.Getenv("TWILIO_AUTH_TOKEN"), os.Getenv("TWILIO_FROM")
		if !sidPattern.MatchString(sid) || token == "" || from == "" || m.Code == "" {
			return nil, rejected
		}
		data := url.Values{"To": {m.To}, "From": {from}, "Body": {body}}
		req, err := http.NewRequest("POST", "https://api.twilio.com/2010-04-01/Accounts/"+sid+"/Messages.json", strings.NewReader(data.Encode()))
		if err != nil {
			return nil, err
		}
		req.SetBasicAuth(sid, token)
		req.Header.Set("Content-Type", "application/x-www-form-urlencoded")
		return req, nil
	}
	key, from := os.Getenv("RESEND_API_KEY"), os.Getenv("MAIL_FROM")
	if key == "" || from == "" || !email.MatchString(m.To) {
		return nil, rejected
	}
	data, err := json.Marshal(map[string]any{"from": from, "to": []string{m.To}, "subject": subject, "text": body})
	if err != nil {
		return nil, err
	}
	req, err := http.NewRequest("POST", "https://api.resend.com/emails", bytes.NewReader(data))
	if err != nil {
		return nil, err
	}
	req.Header.Set("Authorization", "Bearer "+key)
	req.Header.Set("Content-Type", "application/json")
	return req, nil
}

func directSend(client *http.Client, m Message) error {
	req, err := providerRequest(m)
	if err != nil {
		return rejected
	}
	resp, err := client.Do(req)
	if err != nil {
		return rejected
	}
	defer resp.Body.Close()
	if resp.StatusCode/100 != 2 {
		return rejected
	}
	return nil
}
