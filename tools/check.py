"""Check the tracked release tree or a downloaded ZIP. Run from any directory."""
import hashlib, re, subprocess, sys, zipfile, struct
from pathlib import Path
from urllib.parse import unquote

base=Path(__file__).resolve().parents[1]
manifest=base/'SHA256SUMS'
update=sys.argv[1:]==['--update']
if (base/'.git').exists():
    files=subprocess.check_output(['git','ls-files','-z'],cwd=base).decode().strip('\0').split('\0')
elif update:
    sys.exit('Use a Git checkout to update the file list.')
else:
    files=[l.split('  ',1)[1] for l in manifest.read_text().splitlines()]
names=sorted(set(files)-{'SHA256SUMS'})
sums=[]
for name in names:
    path=base/name
    if not path.resolve().is_relative_to(base) or path.is_symlink():sys.exit('Unsafe path '+name)
    data=path.read_bytes()
    sums.append(hashlib.sha256(data).hexdigest()+'  '+name+'\n')
    if name.endswith('.md'):
        for link in re.findall(r'\]\(([^)]+)\)',data.decode()):
            target=unquote(link.split('#')[0])
            if not target or target.startswith(('http://','https://')):continue
            dest=(path.parent/target).resolve().relative_to(base).as_posix()
            if dest not in names and not any(n.startswith(dest+'/') for n in names):
                sys.exit('Broken link '+name+' -> '+target)
    if name.endswith('.3mf'):
        with zipfile.ZipFile(path) as z:
            if z.testzip() or '3D/3dmodel.model' not in z.namelist():sys.exit('Invalid 3MF '+name)
    if name.endswith('.stl'):
        triangles=struct.unpack_from('<I',data,80)[0]
        if not triangles or len(data)!=84+50*triangles:sys.exit('Invalid binary STL '+name)
result=''.join(sums)
if update:manifest.write_bytes(result.encode())
if manifest.read_bytes()!=result.encode():sys.exit('SHA256SUMS mismatch')
print('OK',len(names),'files checked')
