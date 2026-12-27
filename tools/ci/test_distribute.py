"""Offline tests for store distribution of an existing GitHub release."""
import hashlib
import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import zipfile

from core import TARGETS
import distribute


class DistributionTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.bundle = Path(temp.name)
        (self.bundle / 'notes.md').write_text('Release notes')
        self.config = json.loads(distribute.CONFIG.read_text())
        self.manifest = {
            'versions': {'main': '1.7.0', 'compat': '1.7.0'},
            'source': {'main': 'a' * 40, 'compat': 'b' * 40},
            'targets': [dict(target=t, version='1.7.0', jar=t + '.jar', sha256='c' * 64) for t in TARGETS],
        }

    def plan(self, platform='both', target='all'):
        return distribute.distribution_plan(self.bundle, self.manifest, self.config, platform, target)

    def test_approved_notes_are_separate_from_candidate(self):
        tagged = self.bundle / 'notes.md'
        self.assertEqual(distribute.select_notes(self.bundle, self.manifest, ''), tagged)
        approved = self.bundle / 'docs/distribution/1.7.0/notes.md'
        approved.parent.mkdir(parents=True)
        approved.write_bytes(b'Approved notes with screenshots')
        digest = hashlib.sha256(approved.read_bytes()).hexdigest()
        selected = distribute.select_notes(self.bundle, self.manifest, digest, self.bundle)
        self.assertEqual(selected, approved)
        jobs = distribute.distribution_plan(self.bundle, self.manifest, self.config, 'both', 'all', selected)
        self.assertEqual({j['notes'] for j in jobs}, {digest})
        approved.write_bytes(b'Changed notes')
        with self.assertRaisesRegex(ValueError, 'digest mismatch'):
            distribute.select_notes(self.bundle, self.manifest, digest, self.bundle)
        self.assertEqual(tagged.read_text(), 'Release notes')

    def test_matrix_and_dependencies(self):
        jobs = self.plan()
        self.assertEqual(len(jobs), 2 * len(TARGETS))
        self.assertEqual({(j['platform'], j['target']) for j in jobs},
                         {(s, t) for s in ('curseforge', 'modrinth') for t in TARGETS})
        for j in jobs:
            self.assertEqual(j['target'], f"{j['minecraft']}-{j['loader']}")
            self.assertEqual(j['java'], 17 if j['minecraft'].startswith('1.20.') else 21)
            self.assertEqual(j['jar'], j['target'] + '.jar')
            self.assertIn('minecraft-transit-railway(required)', j['dependencies'])
            self.assertEqual('fabric-api(required)' in j['dependencies'], j['loader'] == 'fabric')
            for slug in ('journeymap', 'xaeros-world-map'):
                self.assertIn(slug + '(optional)', j['dependencies'])
            for slug in ('antique-atlas-4', 'embers-atlas', 'surveyor-map-framework'):
                self.assertEqual(slug + '(optional)' in j['dependencies'],
                                 j['minecraft'] in ('1.20.1', '1.21.1'))

    def test_single_retry_and_bad_filters(self):
        job, = self.plan('modrinth', '1.21.1-fabric')
        self.assertEqual(job['project'], self.config['projects']['modrinth'])
        self.assertEqual(job['target'], '1.21.1-fabric')
        with self.assertRaises(ValueError):
            self.plan('github')
        with self.assertRaises(ValueError):
            self.plan(target='*.jar')

    def test_reject_nonrelease_and_wrong_candidate(self):
        for tag in ('snapshot', 'v1.7.0-rc1', 'main', '1.7.0'):
            with self.assertRaises(ValueError):
                distribute.restore_release('repo', tag, self.bundle)
        for attr in ('draft', 'prerelease'):
            flags = {'draft': False, 'prerelease': False, attr: True}
            with patch.object(distribute, 'release_by_tag', return_value=flags), self.assertRaises(ValueError):
                distribute.restore_release('repo', 'v1.7.0', self.bundle)
        with self.assertRaisesRegex(ValueError, 'Different candidate'):
            self.restore(expected='f' * 64)
        with self.assertRaisesRegex(ValueError, 'Source tag'):
            self.restore(bad_tag=True)
        with self.assertRaisesRegex(ValueError, 'Bad asset'):
            self.restore(tamper=True)

    def restore(self, expected=None, bad_tag=False, tamper=False):
        archive = io.BytesIO()
        with zipfile.ZipFile(archive, 'w') as z:
            z.writestr('evidence/report.xml', b'report')
        files = {'SHA256SUMS': b'sums', 'MANUAL-VALIDATION.md': b'checklist',
                 'validation-evidence.zip': archive.getvalue()}
        files.update({r['jar']: b'jar' for r in self.manifest['targets']})
        self.manifest['files'] = {n: {'sha256': hashlib.sha256(v).hexdigest()} for n, v in files.items()}
        files[distribute.MANIFEST] = json.dumps(self.manifest).encode()
        digest = hashlib.sha256(files[distribute.MANIFEST]).hexdigest()
        if tamper:
            files['SHA256SUMS'] = b'changed'
        release = dict(draft=False, prerelease=False, assets=[{'name': name} for name in files],
                       body=f'Manifest SHA-256: `{digest}`')
        tags = {'v1.7.0': 'a' * 40, 'v1.7.0-mc1.20': ('c' if bad_tag else 'b') * 40}
        with (patch.object(distribute, 'release_by_tag', return_value=release),
              patch.object(distribute, 'asset_content', side_effect=lambda a: files[a['name']]),
              patch.object(distribute, 'existing_tag', side_effect=lambda repo, ref: tags[ref]),
              patch.object(distribute, 'read_source', return_value='Tagged notes'),
              patch.object(distribute, 'check_bundle', return_value=self.manifest) as check):
            result = distribute.restore_release('repo', 'v1.7.0', self.bundle, expected)
            check.assert_called_once_with(self.bundle, 'candidate')
            return result

    def test_rebuilds_evidence_and_uses_tagged_notes(self):
        self.assertEqual(self.restore(), self.manifest)
        self.assertEqual((self.bundle / 'notes.md').read_text(), 'Tagged notes')
        self.assertEqual((self.bundle / 'evidence/report.xml').read_bytes(), b'report')
