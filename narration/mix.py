"""Mix original, time-coded narration over the CC BY Big Buck Bunny soundtrack."""
from pathlib import Path
import os,sys,subprocess,tempfile,wave,hashlib
out=Path(sys.argv[1]).resolve()
root=Path(__file__).resolve().parent
def run(*a):subprocess.run(a,check=True)
with tempfile.TemporaryDirectory() as folder:
    tmp=Path(folder)
    music=tmp/'music.wav'
    if os.getenv("BUNNY_WAV"):
        music=Path(os.environ["BUNNY_WAV"])
    else:
        url='https://upload.wikimedia.org/wikipedia/commons/transcoded/c/c0/Big_Buck_Bunny_4K.webm/Big_Buck_Bunny_4K.webm.480p.vp9.webm'
        run('curl','-fsSL',url,'-o',tmp/'video.webm')
        if hashlib.sha256((tmp/'video.webm').read_bytes()).hexdigest()!='6d6c5ab5862cadec8c61cdba8044526bff3350b715657c7c3a9e575c491769d0':
            raise ValueError("Source changed. Recheck timing before mixing.")
        run('ffmpeg','-v','error','-i',tmp/'video.webm','-vn','-ar','24000','-ac','1',music)
    args=['ffmpeg','-v','error','-y','-i',music]
    filters=[]
    maps=[]
    for i,(voice,tag) in enumerate([('te','tel'),('hi','hin'),('en-us','eng')],1):
        speech=tmp/(tag+'.wav')
        with wave.open(str(speech),'wb') as w:
            w.setparams((1,2,22050,0,'NONE',''))
            for line in (root/'lines.txt').read_text().splitlines():
                cells=line.split('|')
                start=int(cells[0])*22050
                if start<w.tell():raise ValueError(line)
                w.writeframes(bytes(2*(start-w.tell())))
                phrase=tmp/'line.wav'
                run('espeak-ng','-v',voice,'-s','145','-a','145','-w',phrase,cells[i])
                with wave.open(str(phrase)) as f:
                    assert f.getframerate()==22050
                    w.writeframes(f.readframes(f.getnframes()))
        args+=['-i',speech]
        filters.append(f'[0:a]volume=0.32[bed{i}];[bed{i}][{i}:a]amix=inputs=2:duration=first:normalize=0,alimiter=limit=0.94[v{i}]')
        maps+=['-map',f'[v{i}]',f'-metadata:s:a:{i-1}','language='+tag]
    run(*args,'-filter_complex',';'.join(filters),*maps,'-ar','24000','-ac','1','-c:a','aac','-b:a','44k','-movflags','+faststart',out)
