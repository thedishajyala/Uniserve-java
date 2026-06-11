# UniServe Java Backend

## Config

Secrets live in **`src/main/resources/application.yml`** (gitignored — never pushed).

First-time setup:

```bash
cp src/main/resources/application.yml.example src/main/resources/application.yml
# then edit application.yml with your real MongoDB, JWT, and Razorpay values
```

## Run

From the `backend` folder:

```bash
./mvnw spring-boot:run
```

Server: **http://localhost:5001**

## Frontend

```env
VITE_API_URL=http://localhost:5001/api
VITE_SOCKET_URL=http://localhost:5001
VITE_RAZORPAY_KEY_ID=rzp_test_xxxxx
```
