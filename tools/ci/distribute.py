"""Verify a published GitHub release and prepare one mc-publish job per JAR and store."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import tempfile

from core import MAIN, TARGETS, output, require, sha256, summary
from github_api import asset_content, extract_zip, release_by_tag, repository
from pipeline import check_bundle, read_source
from publish import existing_tag, tags_for

CONFIG = Path(__file__).with_name('distribution.json')
MANIFEST = 'release-manifest.json'


def select_notes(bundle, manifest, expected_hash, root=CONFIG.parents[2]):
    if not expected_hash:
        return bundle / 'notes.md'
    version = manifest['versions']['main']
    notes = root / 'docs' / 'distribution' / version / 'notes.md'
    require(sha256(notes) == expected_hash.lower(), 'Approved store notes digest mismatch')
    return notes


def distribution_plan(bundle, manifest, config, platform, target, notes=None):
    digest = sha256(notes or bundle / 'notes.md')
    projects = config['projects']
    require(platform == 'both' or platform in projects, 'Unknown destination')
    require(target == 'all' or target in TARGETS, 'Unknown target')
    jobs = []
    for row in manifest['targets']:
        if target not in ('all', row['target']):
            continue
        branch, mc, loader = TARGETS[row['target']]
        version = row['version']
        dependencies = []
        for dep in config['dependencies']:
            if loader not in dep.get('loaders', [loader]) or mc not in dep.get('minecraft', [mc]):
                continue
            dependencies.append(f"{dep['curseforge']}({dep['type']}){{modrinth:{dep['modrinth']}}}")
        for store, project in projects.items():
            if platform in ('both', store):
                jobs.append(dict(platform=store, project=project, target=row['target'],
                                 version=version, minecraft=mc, loader=loader,
                                 java=21 if branch == MAIN else 17,
                                 name=f"MTR Map Overlay {version} · {mc} {config['loaders'][loader]}",
                                 jar=row['jar'], sha256=row['sha256'], notes=digest,
                                 dependencies='\n'.join(dependencies)))
    require(jobs, 'Empty distribution plan')
    return jobs


def restore_release(repo, tag, bundle, expected_hash=None):
    """Reconstruct the original candidate after Actions artifact expiry."""
    require(re.fullmatch(r'v[0-9]+\.[0-9]+\.[0-9]+', tag), 'Expected a stable vX.Y.Z tag')
    release = release_by_tag(repo, tag)
    require(release and not release['draft'] and not release['prerelease'], 'Expected a published stable release')
    assets = {a['name']: a for a in release['assets']}
    require(len(assets) == len(release['assets']), 'Duplicate GitHub asset')
    raw = asset_content(assets[MANIFEST])
    digest = hashlib.sha256(raw).hexdigest()
    require(f'Manifest SHA-256: `{digest}`' in release['body'], 'Release manifest digest mismatch')
    require(not expected_hash or expected_hash == digest, 'Different candidate published')
    manifest = json.loads(raw)
    require(manifest['versions'] == dict(main=tag[1:], compat=tag[1:]), 'Wrong release version')
    for ref, sha in tags_for(manifest).items():
        require(existing_tag(repo, ref) == sha, f'Source tag mismatch: {ref}')
    names = {r['jar'] for r in manifest['targets']}
    require(all(re.fullmatch(r'[A-Za-z0-9.+_-]+\.jar', n) for n in names), 'Invalid release filename')
    require(set(assets) == names | {MANIFEST, 'MANUAL-VALIDATION.md', 'SHA256SUMS', 'validation-evidence.zip'},
            'Unexpected release asset set')
    (bundle / MANIFEST).write_bytes(raw)
    for name in sorted(set(assets) - {MANIFEST}):
        payload = asset_content(assets[name])
        require(hashlib.sha256(payload).hexdigest() == manifest['files'][name]['sha256'], f'Bad asset: {name}')
        (bundle / name).write_bytes(payload)
    notes = read_source(repo, manifest['source']['main'], f'docs/releases/{tag}.md')
    (bundle / 'notes.md').write_bytes(notes.encode())
    with tempfile.TemporaryDirectory() as evidence:
        extract_zip((bundle / 'validation-evidence.zip').read_bytes(), evidence)
        shutil.move(Path(evidence) / 'evidence', bundle / 'evidence')
    return check_bundle(bundle, 'candidate')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--tag', required=True)
    parser.add_argument('--platform', default='both')
    parser.add_argument('--target', default='all')
    parser.add_argument('--manifest-sha256')
    parser.add_argument('--notes-sha256')
    parser.add_argument('--out', type=Path, default=Path('distribution'))
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        bundle = Path(tmp)
        manifest = restore_release(repository(), args.tag, bundle, args.manifest_sha256)
        notes = select_notes(bundle, manifest, args.notes_sha256)
        jobs = distribution_plan(bundle, manifest, json.loads(CONFIG.read_text()), args.platform, args.target, notes)
        args.out.mkdir(parents=True, exist_ok=False)
        shutil.copyfile(notes, args.out / 'notes.md')
        summary(f"Store notes SHA-256 `{jobs[0]['notes']}`")
        for name in {j['jar'] for j in jobs}:
            shutil.copyfile(bundle / name, args.out / name)
        summary(f"### {args.tag} distribution plan\n\nManifest SHA-256 `{sha256(bundle / MANIFEST)}`\n\n"
                "| Store | Project | File | SHA-256 |\n| --- | --- | --- | --- |")
        for job in jobs:
            summary(f"| {job['platform']} | {job['project']} | {job['jar']} | `{job['sha256']}` |")
        output(matrix=json.dumps({'include': jobs}, separators=(',', ':')))


if __name__ == '__main__':
    main()
