#!/usr/bin/env sh
#
# Publish the i18n4k libraries to the local Maven repository
# (~/.m2/repository) together with their PGP signatures.
#
# The Kotlin Toolchain never signs publications sent to its special
# `mavenLocal` repository. The `mavenLocalSigned` repository defined in
# templates/publish.module-template.yaml writes to the same local repository
# but uses a custom ID, so it gets the regular (signed) publication pipeline.
#
# The key below is a throw-away EXAMPLE key that is safe to commit. It must
# never be used for Maven Central or for signatures that other people should
# trust. Replace the key, its ID and the passphrase with your own values if you
# need a real local signing key.
#
# Usage:
#   ./publish-signed-to-maven-local.sh
#   ./publish-signed-to-maven-local.sh -m i18n4k-core --transitive
#
set -eu

# Long key ID of the example key below (as printed by `gpg --list-keys`).
KOTLIN_TOOLCHAIN_SIGNING_KEY_ID="769017E1B3C904CF"

# Passphrase of the example key below.
KOTLIN_TOOLCHAIN_SIGNING_KEY_PASSPHRASE="i18n4k-local-passphrase"

# ASCII-armored PGP private key (example key, no real-world trust).
KOTLIN_TOOLCHAIN_SIGNING_KEY='-----BEGIN PGP PRIVATE KEY BLOCK-----
Comment: 769017E1 B3C904CF 5A8132E8 17F5B57D  B226766A 1EC45A26
Comment: FCA59816 7667FA79
Comment: i18n4k local signing <local@i18n4k.invalid>

lJYGaw3klxsAAAAgH2YG80ZareHaq+cTz1xXMT+OPFvSqFOj0DewAp8LUvf9JgkC
FATNaaHqGDeTtndanZukKmHOAwQQSn3i9mXwVBdBLQ1UWbNq2IhJYvEC9TozYpw3
bawiSNyYlyvPxmoJbSvGQGrDQwEsUVJEaKcYmFw92kZ37CwyiUPtiWdXUdTcSBZo
iXMUcTxrKqTCvgYfGwoAAABPIqEGdpAX4bPJBM9agTLoF/W1fbImdmoexFom/KWY
FnZn+nkFgmsN5JcCHgkGFQ4MCgkIBRYAAQIDBAsJCAcHJwkCCAIHAgUJCWYBgAKb
AwAAAAD36iD8JHXUgA09ogUbHS/ZHyXj6R8Q4QUKq4eyDBQbAUXW+1Xjy90qgIA6
SfPauB9Ijjz8oVbmUn852UQOGRR8mUjl7moi8xOxIepSduN/QSxiwJW8d2ZoM6rO
JMI9xM9tWQ+0K2kxOG40ayBsb2NhbCBzaWduaW5nIDxsb2NhbEBpMThuNGsuaW52
YWxpZD7CmAYTGwoAAAApIqEGdpAX4bPJBM9agTLoF/W1fbImdmoexFom/KWYFnZn
+nkFgmsN5JcAAAAAbiAg7wL0DcqddqvQAEHc9QK2ZgCtKseM2bpWyDh32JRhWk5f
n9trr1sf+w5o6+P4+CC+NLRfWp09/NiHNUZjhcXMbAQMKt4lv/Pbo90ImSVnET+I
fyFuWVt/uFxjx6owxu4B
=aS8P
-----END PGP PRIVATE KEY BLOCK-----'

export KOTLIN_TOOLCHAIN_SIGNING_KEY_ID
export KOTLIN_TOOLCHAIN_SIGNING_KEY_PASSPHRASE
export KOTLIN_TOOLCHAIN_SIGNING_KEY

cd "$(dirname "$0")"
exec ./kotlin publish mavenLocalSigned "$@"
