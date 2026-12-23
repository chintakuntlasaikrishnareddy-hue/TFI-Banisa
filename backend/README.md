# Account service

Run from this folder using the Go version in go.mod. Set DATABASE_URL to a private PostgreSQL database with table creation permission. Provide OTP_SECRET (at least 32 random bytes encoded as hex), DELIVERY_URL (HTTPS) and DELIVERY_TOKEN through a secret manager. Keep these out of Android and source control.

Run `go run .` behind a TLS reverse proxy forwarding POST /auth to 127.0.0.1:8080. Set auth_endpoint in res/values/auth.xml to that full public HTTPS URL including /auth before building Android. Blank disables new registration. Existing local users unlock first and bind a verified account. Profile data stays on this device.

The delivery adapter must accept bearer-authenticated JSON POST with To, Event and Code fields. Route codes to email or international mobile numbers, return 2xx only after acceptance. Codes expire after five minutes with a 30-second resend delay. Mobile users should verify an alert email in Profiles. Security alerts have empty Code. Delivery failures for alerts are logged without retry. Add durable retries, gateway rate limits, monitoring and redaction of request bodies before production. Global logout takes effect on the next session check.

Run `go test ./...` with TEST_DATABASE_URL pointing at an isolated disposable database for integration coverage. Tests use fake delivery. Run `go vet ./...` as well.

## Optional direct delivery

For direct delivery set DELIVERY_MODE=direct instead of configuring DELIVERY_URL and DELIVERY_TOKEN. Supply RESEND_API_KEY and MAIL_FROM for a verified Resend sender, plus TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN and TWILIO_FROM for an SMS sender authorized for the destination country. This mode requires both providers. Database and OTP secret settings remain required. Use server secrets only. Enabling this mode can incur charges when requests arrive. Keep the service offline until authorized and rate limited.

Run `go test -run TestDelivery -v` to check routing without network calls or credentials. Provider acceptance does not guarantee inbox or handset delivery.

For email only use DELIVERY_MODE=email with RESEND_API_KEY and MAIL_FROM. It rejects mobile IDs before database access and requires no SMS credentials. Provider quotas and billing are external. Keep offline without authorization.
