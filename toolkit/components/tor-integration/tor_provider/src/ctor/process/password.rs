// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use rand::{rngs::OsRng, Rng};
use sha1::{Digest, Sha1};

/// Hash a password to pass it as a HashedControlPassword to c-tor.
/// This function will generate a random salt using a cryptographically secure
/// RNG.
pub(super) fn hash_password(password: &[u8]) -> String {
    // Generate the salt
    let salt = OsRng.gen();
    hash_password_with_salt(password, salt)
}

/// Hash a password given a certain salt.
///
/// This function implements the S2K algorithm (RFC 2440 section 3.6.1.3) with
/// the parameters specified in the control port spec:
/// https://spec.torproject.org/control-spec/implementation-notes.html#authentication
fn hash_password_with_salt(password: &[u8], salt: [u8; 8]) -> String {
    // 0-7: salt
    // 8: coded count
    // 9-28: sha1 hash
    let mut hash: [u8; 29] = Default::default();
    hash[0..8].copy_from_slice(&salt);
    // What we have always used in Tor Browser...
    const CODED_COUNT: u8 = 96;
    hash[8] = CODED_COUNT;
    const EXP_BIAS: u8 = 6;
    let mut count = ((16 + (CODED_COUNT & 15)) as usize) << ((CODED_COUNT >> 4) + EXP_BIAS);
    let mut hasher = Sha1::new();
    let mut input = Vec::new();
    input.extend_from_slice(&salt);
    input.extend_from_slice(password);
    while count > input.len() {
        hasher.update(&input);
        count -= input.len();
    }
    hasher.update(&input[0..count]);
    hash[9..].copy_from_slice(hasher.finalize().as_slice());
    let mut as_hex = hex::encode(hash);
    as_hex.insert_str(0, "16:");
    as_hex
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_password_hashing() {
        // Notice: the expected values were generated with a node.js script that
        // adapts Tor Browser's implementation of the same algorithm.
        //
        // https://gitlab.torproject.org/tpo/applications/tor-browser/-/work_items/45532#note_3504597
        // https://gitlab.torproject.org/-/project/472/uploads/448e5d2034d0db32b01f588cdd530941/test.js

        assert_eq!(
            hash_password_with_salt(&[1, 2, 3, 4], [8, 7, 6, 5, 4, 3, 2, 1]),
            "16:080706050403020160f11589f5f28f76b80c51ab7b2d16e3fa6add1376"
        );
        assert_eq!(
            hash_password_with_salt(&[], [8, 7, 6, 5, 4, 3, 2, 1]),
            "16:080706050403020160bec5a4599b67e692a44337cce6d2ff0a06dc785f"
        );
        assert_eq!(
            hash_password_with_salt(b"test", [8, 7, 6, 5, 4, 3, 2, 1]),
            "16:08070605040302016053f91e36474b8b861d56ff04a80e7d2418ac8d1a"
        );
        assert_eq!(
            hash_password_with_salt(&[0, 0, 0, 0, 0, 0, 0, 0], [8, 7, 6, 5, 4, 3, 2, 1]),
            "16:080706050403020160d348d359ce29750d3f3077a2e0e4af2833bc0de9"
        );

        assert_eq!(
            hash_password_with_salt(&[1, 2, 3, 4], Default::default()),
            "16:0000000000000000604a7ead64f88c7041d27044655c595f253e09e61d"
        );
        assert_eq!(
            hash_password_with_salt(&[], Default::default()),
            "16:0000000000000000601adc95bebe9eea8c112d40cd04ab7a8d75c4f961"
        );
        assert_eq!(
            hash_password_with_salt(b"test", Default::default()),
            "16:0000000000000000607f29e6c3a0a6a8fd2817d35c1a21928823b8873e"
        );
        assert_eq!(
            hash_password_with_salt(&[0, 0, 0, 0, 0, 0, 0, 0], Default::default()),
            "16:0000000000000000601adc95bebe9eea8c112d40cd04ab7a8d75c4f961"
        );

        assert_eq!(
            hash_password_with_salt(&[7], [243, 148, 245, 83, 137, 31, 93, 25]),
            "16:f394f553891f5d19605c9028ecf78ed7120157e4ab6dee3a036a887c4e"
        );
        assert_eq!(
            hash_password_with_salt(&[76, 166], [62, 53, 54, 169, 102, 172, 159, 59]),
            "16:3e3536a966ac9f3b60e995a2541096d00daf23adad3c9298a175a8cb18"
        );
        assert_eq!(
            hash_password_with_salt(&[225, 219, 47], [137, 123, 2, 155, 74, 186, 154, 192]),
            "16:897b029b4aba9ac0606db5caf28e9e064313587c3948c9a66c88061d0e"
        );
        assert_eq!(
            hash_password_with_salt(&[208, 20, 188, 136], [214, 144, 44, 145, 5, 75, 248, 0]),
            "16:d6902c91054bf800607ef91dd60969f8e1f76ebaa02e57b9e5386cd293"
        );
        assert_eq!(
            hash_password_with_salt(
                &[70, 83, 61, 118, 57],
                [160, 187, 214, 117, 223, 143, 101, 145]
            ),
            "16:a0bbd675df8f6591606bfa76063c1f91c0534d4df674e4d79b66515523"
        );
        assert_eq!(
            hash_password_with_salt(
                &[186, 133, 186, 154, 42, 54],
                [104, 163, 49, 236, 93, 105, 28, 250]
            ),
            "16:68a331ec5d691cfa60e59fb6e40755a787f49590404057b64bf509b8ef"
        );
        assert_eq!(
            hash_password_with_salt(
                &[224, 230, 142, 12, 136, 66, 204],
                [91, 82, 85, 108, 91, 117, 170, 68]
            ),
            "16:5b52556c5b75aa44602cc989a2276b5217bfbd6cc2100c9361243a5257"
        );
        assert_eq!(
            hash_password_with_salt(
                &[59, 181, 127, 225, 193, 2, 116, 109],
                [173, 59, 249, 42, 175, 151, 126, 227]
            ),
            "16:ad3bf92aaf977ee36038d786a9762af0dc5894cc2ce2a8dd6da08b7176"
        );
        assert_eq!(
            hash_password_with_salt(
                &[7, 1, 141, 247, 43, 106, 76, 50, 109],
                [110, 176, 254, 13, 140, 194, 136, 165]
            ),
            "16:6eb0fe0d8cc288a5602658d1bf7ecb401c9a8a0b3bcd52223284fbab1d"
        );
        assert_eq!(
            hash_password_with_salt(
                &[156, 33, 63, 242, 24, 205, 147, 175, 24, 50],
                [146, 95, 86, 163, 228, 81, 10, 169]
            ),
            "16:925f56a3e4510aa960ae77c62fc67654c0acc9c621aa9e791c2effed49"
        );

        assert_eq!(
            hash_password_with_salt(
                &[246, 114, 41, 191, 58, 37, 38, 113, 202, 170, 73, 126, 84, 134, 0, 156],
                [174, 73, 213, 126, 93, 4, 202, 81]
            ),
            "16:ae49d57e5d04ca5160c108333dc45868726ccb357d0c9085b7ebe2eb27"
        );
        assert_eq!(
            hash_password_with_salt(
                &[
                    34, 241, 143, 224, 110, 7, 114, 181, 200, 111, 136, 23, 107, 238, 122, 26, 6,
                    62, 169, 223, 143, 169, 29, 102, 143, 242, 149, 80, 114, 18, 140, 212
                ],
                [187, 170, 79, 31, 206, 8, 144, 158]
            ),
            "16:bbaa4f1fce08909e60176affa40e8fa78e9cbbc8697f0a0c78740655d3"
        );
        assert_eq!(
            hash_password_with_salt(
                &[
                    53, 196, 61, 207, 68, 83, 241, 27, 236, 11, 236, 59, 55, 98, 32, 194, 53, 88,
                    25, 181, 254, 136, 214, 242, 7, 188, 86, 235, 247, 47, 203, 187, 62, 155, 177,
                    206, 216, 90, 250, 88, 71, 232, 96, 146, 162, 118, 216, 98, 35, 114, 87, 147,
                    104, 57, 9, 82, 212, 48, 178, 137, 231, 210, 173, 246
                ],
                [71, 51, 99, 87, 210, 190, 92, 154]
            ),
            "16:47336357d2be5c9a60ca97bff08d6bb723af1994e46f2907a8d1170be3"
        );
    }
}
