import importlib.util
from pathlib import Path
import unittest
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location(
    "release_gate_600",
    Path(__file__).parents[1] / "release_gate_600.py",
)
gate = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(gate)


class ReleaseGate600Tests(unittest.TestCase):
    def test_only_exact_final_package_and_build_can_be_released(self):
        valid = "package: name='com.instagram.insfav' versionCode='24' versionName='6.0.0'"
        gate.check_manifest(valid)
        invalid = [
            valid.replace("'24'", "'23'"),
            valid.replace("'6.0.0'", "'5.0.0'"),
            valid.replace("com.instagram.insfav", "com.instagram.insfav.plus"),
            valid + "\napplication-debuggable",
            valid.replace("'6.0.0'", "'6.0.0-debug'"),
        ]
        for value in invalid:
            with self.subTest(value=value), self.assertRaises(gate.GateError):
                gate.check_manifest(value)

    def test_existing_certificate_pin_is_mandatory_and_normalized(self):
        with self.assertRaises(gate.GateError):
            gate.fingerprint("")
        self.assertEqual(gate.fingerprint("AB:" * 31 + "AB"), "ab" * 32)

    def test_only_one_verified_signer_is_accepted(self):
        cert = "ab" * 32
        with patch.object(
            gate, "captured",
            return_value=f"Number of signers: 1\\nSigner #1 certificate SHA-256 digest: {cert}",
        ):
            self.assertEqual(gate.apk_certificate("apksigner", "candidate.apk"), cert)
        with patch.object(
            gate, "captured",
            return_value=(
                "Number of signers: 2\\n"
                f"Signer #1 certificate SHA-256 digest: {cert}\\n"
                f"Signer #2 certificate SHA-256 digest: {'cd' * 32}"
            ),
        ):
            with self.assertRaises(gate.GateError):
                gate.apk_certificate("apksigner", "candidate.apk")

    def test_missing_secrets_block_configuration(self):
        with self.assertRaises(gate.GateError):
            gate.configuration({})


if __name__ == "__main__":
    unittest.main()
