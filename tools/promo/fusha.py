"""Standard Arabic soundtrack for the showcase. The scenes stay unchanged."""
from pathlib import Path
import sys, wave, os, re
lines=[
 (3.28,'يَا دُكْتُورُ، كَمْ بَقِيَ عَلَيَّ مِنَ الْحِسَابِ؟'),
 (3.55,'سُؤَالٌ تَسْمَعُهُ فِي الصَّيْدَلِيَّةِ كُلَّ يَوْمٍ.'),
 (3.93,'مَعَ دَفْتَرِ صَيْدَلِيَّةِ رَعْدٍ، الْجَوَابُ بَيْنَ يَدَيْكَ.'),
 (4.29,'اِبْحَثْ بِاسْمِ الزَّبُونِ، أَوْ بِرَقْمِ هَاتِفِهِ، أَوْ بِمَنْطِقَتِهِ.'),
 (4.21,'هَذَا أَمِيرٌ، عَلَيْهِ مِئَةٌ وَثَلَاثَةَ عَشَرَ أَلْفَ دِينَارٍ.'),
 (5.05,'رَاجِعْ تَوَارِيخَ الشِّرَاءِ وَالسَّدَادِ، وَاسْمَ مَنْ سَجَّلَ كُلَّ حَرَكَةٍ.'),
 (4.81,'أَتُرِيدُ إِرْسَالَ الْحِسَابِ؟ رَاجِعِ الْكَشْفَ وَشَارِكْهُ عَبْرَ وَاتْسَابْ.'),
 (4.66,'مَنْ تَأَخَّرَ عَنِ السَّدَادِ؟ تَحَقَّقْ مِنَ الْمَبْلَغِ وَمُدَّةِ التَّأْخِيرِ.'),
 (4.73,'وَفِي نِهَايَةِ الدَّوَامِ، رَاجِعْ تَحْصِيلَاتِ الْيَوْمِ وَمَجْمُوعَ الدُّيُونِ.'),
 (4.35,'وَتُظْهِرُ لَكَ التَّقَارِيرُ حَرَكَةَ الْحِسَابَاتِ طَوَالَ الشَّهْرِ.'),
 (4.16,'إِذَا نَقَصَ دَوَاءٌ، فَأَضِفْهُ إِلَى قَائِمَةِ الشِّرَاءِ.'),
 (4.95,'دَفْتَرُ صَيْدَلِيَّةِ رَعْدٍ، خَمْسَةُ أَشْهُرٍ مِنَ الِاسْتِخْدَامِ الْفِعْلِيِّ.'),
 (5.35,'هَلْ لَدَيْكَ فِكْرَةُ تَطْبِيقٍ لِمَشْرُوعِكَ؟ رَاسِلْنِي، لِنُحَوِّلَهَا إِلَى وَاقِعٍ.'),
]
def piper_record():
    from piper import PiperVoice,SynthesisConfig
    from huggingface_hub import hf_hub_download
    f='ar/ar_JO/kareem/medium/ar_JO-kareem-medium.onnx'
    model,config=[hf_hub_download('rhasspy/piper-voices',f+ext) for ext in ('','.json')]
    voice=PiperVoice.load(model,config_path=config)
    voice.use_tashkeel=False  # Retain manually entered case endings.
    # Number and hamza pronunciation tests. Keep the written copy unchanged.
    takes={1:lines[0][1], 5:lines[4][1], 9:'وَفِي نِهَايَةِ الدَّوَامِ، رَاجِعِ التَّحْصِيلَاتِ وَالدُّيُونَ.',
           11:'يَا دُكْتُورُ، كَمْ تَبَقَّى عَلَيَّ مِنَ الْحِسَابِ؟',
           12:'يَا دُكْتُورُ، مَا الْمَبْلَغُ الْمُتَبَقِّي عَلَيَّ؟',
           15:lines[4][1].replace('مِئَةٌ','مِيئَةٌ'),
           25:lines[4][1].replace('مِئَةٌ','مِأَةٌ'),
           35:lines[4][1].replace('مِئَةٌ','مِءَةٌ'),
           45:lines[4][1].replace('مِئَةٌ','مِائَةٌ'),
           55:lines[4][1].replace('مِئَةٌ','مِئَتُنْ'),
           16:'تَابِعْ مَوَاعِيدَ الشِّرَاءِ وَالسَّدَادِ، وَمَنْ سَجَّلَ كُلَّ حَرَكَةٍ.',
           19:'فِي نِهَايَةِ الدَّوَامِ، رَاجِعْ تَحْصِيلَاتِكَ وَالدُّيُونَ.'}
    for i,text in takes.items():
        print(i, [''.join(q) for q in voice.phonemize(text)])
        with wave.open('narration/%02d.wav'%i,'wb') as fp:
            voice.synthesize_wav(text,fp,syn_config=SynthesisConfig(length_scale=1.,noise_scale=.49,noise_w_scale=.59))
def msa_record(group):
    from pathlib import Path
    import torch
    from f5_tts.model import DiT
    from f5_tts.infer.utils_infer import load_model,load_vocoder
    from importlib.resources import files
    from huggingface_hub import hf_hub_download
    from omegaconf import OmegaConf
    import numpy as np,soundfile as sf
    torch.set_num_threads(4)
    torch.set_num_interop_threads(1)
    torch.set_grad_enabled(False)
    cfg=OmegaConf.load(str(files('f5_tts').joinpath('configs/F5TTS_v1_Base.yaml')))
    def download(name):return hf_hub_download('SWivid/Habibi-TTS','Specialized/MSA/'+name)
    vocab=download('vocab.txt')
    model=load_model(DiT,cfg.model.arch,download('model_100000.safetensors'),vocab_file=vocab,device='cpu').eval()
    voc=load_vocoder(vocoder_name='vocos',device='cpu').eval()
    tokens=set(Path(vocab).read_text().splitlines())
    def record(line,seconds,seed,prev='',mel=None):
        if mel is None: mel=torch.zeros(1,0,100)
        sentence=''.join(c for c in re.sub('[ً-ْ]','',prev+line) if c in tokens or c==' ')
        size=mel.shape[1]
        y,_=model.sample(cond=mel,text=[sentence],duration=size+round(seconds*24000/256),steps=16,cfg_strength=2.,sway_sampling_coef=-1,seed=seed)
        return y[:,size:,:].float().contiguous()
    intro="كل حسابات الصيدلية صارت بمكان واحد، وبكل سهولة."
    ref=record(intro,3.78,33)
    for i in range(group,len(lines)+1,4):
        sec,line=lines[i-1]
        y=record(line,sec,401+i,intro+' ',ref)
        x= voc.decode(y.transpose(1,2)).flatten().numpy()
        sf.write('narration/%02d.wav'%i,x*.93/max(.0001,np.abs(x).max()),24000)
        print('cue',i)
if __name__=='__main__':
    Path('narration').mkdir(exist_ok=True)
    g=int(os.getenv('PICKUP_SET','0'))
    if g==0:piper_record()
    else:msa_record(g)
