# Verifying a download

Every jar and POM OpenPojo publishes to Maven Central has a PGP signature beside it: the same name with `.asc`
added. Releases from 1.0.0 on are signed with this key:

```text
pub   rsa4096 2026-12-07
      7B09 0EEC 4DE8 5535 638A  14CF 4990 9E3C 45BD CE8D
uid   Osman Shoukry <oshoukry@openpojo.com>
```

0.8.11 to 0.9.1 were signed with another key, `23D1 81EA 25F5 0820 10AC  D475 874E 8DCF CBE9 B32B`.

To check a jar, fetch the key by its fingerprint and verify the signature:

```bash
V=1.0.0
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar.asc
gpg --keyserver hkps://keyserver.ubuntu.com --recv-keys 7B090EEC4DE85535638A14CF49909E3C45BDCE8D
gpg --verify openpojo-$V.jar.asc openpojo-$V.jar
```

`gpg` answers `Good signature from "Osman Shoukry <oshoukry@openpojo.com>"` and prints the fingerprint above. It also
warns that the key is not certified with a trusted signature: that only says you have not signed the key yourself.
