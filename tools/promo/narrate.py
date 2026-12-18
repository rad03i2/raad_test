"""Render separate synthetic speech cues for the demo's Iraqi Arabic trailer.
The specialized IRQ weights are Apache 2.0. No audio from users, customers,
or real speakers is required. All voice seeds start with an empty prompt.
"""
import os, time
from pathlib import Path
from importlib.resources import files
import torch, numpy as np, soundfile as sf
from huggingface_hub import hf_hub_download
from omegaconf import OmegaConf
from f5_tts.model import DiT
from f5_tts.infer.utils_infer import load_model, load_vocoder
from scipy.signal import find_peaks

cues=[
(3.45,"دكتور، شكد باقي عليه من الحساب؟"),
(3.48,"سؤال يمر عليك باليوم، أكثر من مرّة."),
(3.65,"ويا دفتر صيدلية رعد، الجواب يمّك."),
(4.2,"اكتب اسم الزبون، رقم تلفونه، أو حتى منطقته."),
(4.1,"هذا أمير، باقي عليه مية وثلاثطعش ألف دينار."),
(4.65,"وتعرف بالضبط، شوكت أخذ، وشكد سدّد، ومنو سجّل الحركة."),
(4.45,"تريد تدزّله الحساب؟ راجع الكشف، وشاركه عالواتساب."),
(4.15,"واللي تأخّر بالتسديد، تعرف شكد عليه، ومن يا يوم."),
(3.9,"وبنهاية الدوام، شكد حصّلت اليوم؟ وشكد طلّعت ديون؟"),
(4.2,"بالتقارير، تشوف حركة الشهر كلّها، قدّام عينك."),
(3.8,"وإذا نقص علاج، ضيفه لقائمة الشراء حتى ما تنساه."),
(4.35,"دفتر صيدلية رعد، صار له خمسة أشهر بالشغل الفعلي."),
(4.45,"عندك فكرة تطبيق لمشروعك؟ راسلني، وخلّينا نحچي بالتفاصيل.")
]
out=Path('narration')
out.mkdir(exist_ok=True)
torch.set_num_threads(min(4,os.cpu_count() or 2))
torch.set_num_interop_threads(1)
torch.set_grad_enabled(False)
def download(name):
    for attempt in range(3):
        try: return hf_hub_download("SWivid/Habibi-TTS", "Specialized/IRQ/"+name)
        except Exception:
            if attempt==2: raise
            time.sleep(5)
cfg=OmegaConf.load(str(files('f5_tts').joinpath('configs/F5TTS_v1_Base.yaml')))
print('Loading Iraqi dialect')
vocab=download('vocab.txt')
model=load_model(DiT,cfg.model.arch,download('model_100000.safetensors'),vocab_file=vocab,device='cpu').eval()
vocoder=load_vocoder(vocoder_name='vocos',device='cpu').eval()
tokens=set(Path(vocab).read_text().splitlines())
print('Unknown characters:',set(''.join([x for _,x in cues]))-tokens)
def clean(s): return ''.join(c for c in s if c in tokens or c==' ')
def say(text,sec,seed,cond=None,pre='',steps=20):
    start=time.time()
    if cond is None: cond=torch.zeros(1,0,100)
    n=cond.shape[1]
    y,_=model.sample(cond=cond,text=[clean(pre+text)],duration=n+round(sec*24000/256),
      steps=steps,cfg_strength=2.,sway_sampling_coef=-1,seed=seed)
    mel=y[:,n:,:].float().contiguous()
    wav=vocoder.decode(mel.transpose(1,2)).flatten().numpy()
    print(seed,round(time.time()-start,2),'s',round(float(wav.std()),4),text,flush=True)
    return mel,wav
def f0(x):
    vals=[]
    for j in range(0,len(x)-1024,384):
        y=x[j:j+1024]
        if y.std()<x.std()*.4:continue
        r=np.correlate(y,y,'full')[1023:]
        peaks=find_peaks(r[:322])[0];peaks=peaks[peaks>=70]
        if len(peaks):
            best=peaks[np.argmax(r[peaks])]
            if r[best]>.36*r[0]:vals.append(24000/best)
    return np.median(vals) if vals else 300,len(vals)
def save(name,data):
    sf.write(out/(name+'.wav'),data*.93/max(.001,float(abs(data).max())),24000)
s='كل حسابات الصيدلية صارت بمكان واحد، وبكل سهولة.'
choices=[]
for seed in [33,86,41,102,18]:
    m,x=say(s,4.05,seed,steps=16)
    pitch,frames=f0(x)
    print('Voice candidate',seed,pitch,frames)
    if frames>64 and x.std()>.018: choices.append((abs(pitch-128)-.13*frames,seed,m))
    if 99<pitch<152 and frames>110:break
if not choices: choices.append((1,seed,m))
_,seed,ref=min(choices,key=lambda t:t[0])
print('Chosen synthetic seed',seed)

# Pickups with colloquial spelling to avoid ambiguous pronunciations.
takes=[
 [(1,3.42,"دُكتُور، إشگَد باقِي عَلَيّه مِن الحِساب؟"),(2,3.62,"هذا السُّؤال تِسمَعَه كُل يوم بالصَّيدليّة."),(6,4.58,"وتِعرَف شُوكت اشترى، وشوكت سَدَّد، ومِنُو سَجَّل الحَرَكة.")],
 [(7,4.62,"تريد تِرسِل الحِساب؟ راجِع الكَشف، وشارِكَه عَلى الواتساب."),(8,4.22,"واللّي تأخّر بالتّسديد، تِعرَف المَبلَغ ومُدّة التّأخير."),(9,4.14,"وبِنِهاية الدَّوام، تِشوف تَحصيلات اليوم، ومَجموع الدّيون.")],
 [(13,4.65,"عِندَك فِكرة تَطبيق لِمَشروعَك؟ راسِلني، ونِشتغِل عَليها سَوَه."),(14,3.72,"دُكتور، شْگَد بَاقِي عَلَيَّ مِن الحِسَاب؟"),(15,4.3,"تاريخ الشِّراء والتَّسديد، واسم الصَّيدلي اللِّي سَجَّلها.")],
]
idx=int(os.getenv('PICKUP_SET','0'))
jobs=takes[idx-1] if idx else [(i,d,t) for i,(d,t) in enumerate(cues,1)]
for j,sec,line in jobs:
    _,wav=say(line,sec,440+j,ref,s+' ',16)
    save('%02d'%j,wav)
