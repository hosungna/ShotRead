#!/usr/bin/env python3
"""Create the ShotRead Android upload keystore (PKCS#12, RSA 2048, alias "golftips").

The password is never typed or printed: it is read from the environment variable
GOLFTIPS_KEYSTORE_PASSWORD (a vault named secret available to shell commands).

Output: downloads/golftips-upload.p12
Then store a backup in the vault:
  base64 -w0 downloads/golftips-upload.p12 | vault add-secret GOLFTIPS_KEYSTORE_BASE64 --label 'ShotRead upload keystore (base64)'
"""
import datetime
import os

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives.serialization import pkcs12
from cryptography.x509.oid import NameOID

pwd = os.environ["GOLFTIPS_KEYSTORE_PASSWORD"].encode("utf-8")
key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
subject = issuer = x509.Name([
    x509.NameAttribute(NameOID.COMMON_NAME, "Alex Hosung Na"),
    x509.NameAttribute(NameOID.ORGANIZATION_NAME, "Hosung Na"),
    x509.NameAttribute(NameOID.LOCALITY_NAME, "Los Angeles"),
    x509.NameAttribute(NameOID.STATE_OR_PROVINCE_NAME, "California"),
    x509.NameAttribute(NameOID.COUNTRY_NAME, "US"),
])
now = datetime.datetime.utcnow()
cert = (
    x509.CertificateBuilder()
    .subject_name(subject)
    .issuer_name(issuer)
    .public_key(key.public_key())
    .serial_number(x509.random_serial_number())
    .not_valid_before(now - datetime.timedelta(days=1))
    .not_valid_after(now + datetime.timedelta(days=10000))
    .add_extension(x509.BasicConstraints(ca=False, path_length=None), critical=True)
    .sign(key, hashes.SHA256())
)
data = pkcs12.serialize_key_and_certificates(
    name=b"golftips",
    key=key,
    cert=cert,
    cas=None,
    encryption_algorithm=serialization.BestAvailableEncryption(pwd),
)
ws = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
out = os.path.join(ws, "downloads", "golftips-upload.p12")
with open(out, "wb") as f:
    f.write(data)
print("wrote", out, len(data), "bytes; alias golftips; valid until",
      cert.not_valid_after_utc.date() if hasattr(cert, "not_valid_after_utc") else cert.not_valid_after.date())
