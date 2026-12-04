# RSA keys

Run these commands from `backend/` using OpenSSL. Use a new directory for each key pair.

```sh
mkdir certs
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out certs/private-key.pem
openssl pkey -in certs/private-key.pem -pubout -out certs/public-key.pem
```

The dev profile reads these external files from the `bootRun` working directory. Use separate key pairs for each deployment. Set `RSA_PRIVATE_KEY` and `RSA_PUBLIC_KEY` to absolute `file:` resource URLs in deployed environments. The private key uses unencrypted PKCS#8 PEM, so restrict file access to the application account. Keep both files outside the WAR.
