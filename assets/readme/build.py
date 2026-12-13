"""Draws the README panels: python3 assets/readme/build.py (needs playwright, chromium, pillow)."""
import base64, io, pathlib
from PIL import Image
from playwright.sync_api import sync_playwright

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent.parent
W = 1280


def b64(p):
    return base64.b64encode(pathlib.Path(p).read_bytes()).decode()


def shot(name):
    return f"data:image/png;base64,{b64(HERE / 'shots' / (name + '.png'))}"


FONTS = "".join(
    f"@font-face{{font-family:I;font-weight:{w};src:url(data:font/ttf;base64,{b64(ROOT / 'app/src/main/res/font' / f)})}}"
    for w, f in [(300, "inter_light.ttf"), (400, "inter_regular.ttf"), (500, "inter_medium.ttf"), (600, "inter_semibold.ttf")])

CSS = FONTS + """
*{margin:0;padding:0;box-sizing:border-box}
html,body{background:transparent;font-family:I;color:#F4F5F6;-webkit-font-smoothing:antialiased}
.room{width:1280px;position:relative;overflow:hidden;border-radius:36px;background:#08090A}
.light{position:absolute;border-radius:50%}
.amber{background:radial-gradient(closest-side,rgba(232,161,90,.30),rgba(232,161,90,0))}
.blue{background:radial-gradient(closest-side,rgba(90,125,184,.26),rgba(90,125,184,0))}
.rail{position:absolute;top:0;bottom:0;width:1px;background:rgba(255,255,255,.09)}
.rail:after{content:"";position:absolute;left:-5px;top:54px;width:11px;height:11px;border-radius:50%;
  border:1px solid rgba(255,255,255,.36);background:#08090A}
.in{position:relative;padding:72px 76px}
.glass{position:relative;border-radius:30px;background:linear-gradient(180deg,rgba(255,255,255,.085),rgba(255,255,255,.028));
  box-shadow:0 30px 60px -30px rgba(0,0,0,.8)}
.glass:before{content:"";position:absolute;inset:0;border-radius:inherit;padding:1.4px;
  background:linear-gradient(145deg,rgba(255,255,255,.46),rgba(255,255,255,.07) 32%,rgba(255,255,255,.04) 70%,rgba(255,255,255,.24));
  -webkit-mask:linear-gradient(#000 0 0) content-box,linear-gradient(#000 0 0);-webkit-mask-composite:xor}
h1{font-weight:600;font-size:92px;letter-spacing:-.035em;line-height:1}
h2{font-weight:600;font-size:46px;letter-spacing:-.025em;line-height:1.15}
h3{font-weight:600;font-size:27px;letter-spacing:-.01em}
.sub{font-weight:300;font-size:29px;line-height:1.45;color:#B4B8BF}
p{font-size:21px;line-height:1.55;color:#9A9EA6}
.gold{color:#FFE9C2}
.phone{width:300px;border-radius:44px;padding:10px;background:linear-gradient(160deg,rgba(255,255,255,.20),rgba(255,255,255,.04) 40%,rgba(255,255,255,.12));
  box-shadow:0 40px 80px -30px rgba(0,0,0,.9)}
.phone img{display:block;width:100%;border-radius:35px}
.chip{display:inline-block;padding:12px 19px;border-radius:40px;font-weight:500;font-size:18px;white-space:nowrap;color:#E6E8EB}
"""


def room(inner, extra=""):
    return f"""<div class="room">
<div class="light amber" style="width:900px;height:900px;right:-300px;top:-380px"></div>
<div class="light blue" style="width:1000px;height:1000px;left:-460px;bottom:-500px"></div>
<div class="rail" style="left:30px"></div><div class="rail" style="right:30px"></div>
<div class="in" style="{extra}">{inner}</div></div>"""


hero = room(f"""
<div style="height:640px">
 <div style="position:absolute;left:76px;top:120px;width:560px">
  <div style="width:74px;height:74px;border-radius:50%;border:7px solid rgba(255,255,255,.12);border-top-color:#E8A15A;border-right-color:#E8A15A;border-bottom-color:#E8A15A;transform:rotate(12deg)"></div>
  <h1 style="margin-top:40px">Stay Clean</h1>
  <div class="sub" style="margin-top:26px;width:500px">A quiet guard for Android that holds the door when willpower will not.</div>
  <div style="margin-top:46px;display:flex;gap:14px;width:560px">
   <span class="chip glass">Stays on your phone</span><span class="chip glass">No accounts</span><span class="chip glass">Open source</span></div>
 </div>
 <div class="phone" style="position:absolute;left:632px;top:128px;transform:rotate(-4deg)"><img src="{shot('home')}"></div>
 <div class="phone" style="position:absolute;left:928px;top:66px;transform:rotate(4deg)"><img src="{shot('reward')}"></div>
</div>""")


def step(x, img, title, text):
    return f"""<div style="width:330px;text-align:center"><div class="phone" style="margin:0 auto"><img src="{shot(img)}"></div>
<h3 style="margin-top:34px">{title}</h3><p style="margin-top:8px">{text}</p></div>"""


rise = room(f"""<h2>The block is only half the job.</h2>
<div class="sub" style="margin-top:14px">What you feel in the ten seconds afterwards matters too.</div>
<div style="display:flex;justify-content:space-between;margin-top:56px">
{step(0,'ask','A line to push with','Waiting right above the slider.')}
{step(1,'push','Weight, then give','Haptics build as the knob holds back.')}
{step(2,'risen','Gold, and it stays','The line becomes a kinder one.')}
</div>""")


def pane(n, title, items):
    lis = "".join(f'<div style="font-size:19px;line-height:1.45;color:#B4B8BF;margin-top:16px">{i}</div>' for i in items)
    return f"""<div class="glass" style="width:262px;height:404px;padding:30px 26px">
<div style="font-weight:300;font-size:44px;color:#E8A15A;line-height:1">{n}</div>
<h3 style="margin-top:20px">{title}</h3>{lis}</div>"""


arrow = '<svg width="20" height="24" viewBox="0 0 20 24" style="align-self:center"><path d="M6 4l8 8-8 8" fill="none" stroke="#6F747C" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/></svg>'

layers = room(f"""<h2>Four moves, in order.</h2>
<div class="sub" style="margin-top:14px">Each one assumes the one before it may be tested.</div>
<div style="display:flex;justify-content:space-between;margin-top:48px">
{pane(1,'Notice',['Window changes, pay taps and order notices','Address bars and page wording','A usage-access backup if the guard stops'])}{arrow}
{pane(2,'Decide',['India time from two clocks, the stricter wins','Domain and community fingerprints','A weekly order count'])}{arrow}
{pane(3,'Close',['Black cover first','Shut the tab, then check it shut','Home, and end the app'])}{arrow}
{pane(4,'Rise',['A line to push with','A slider with weight','A call or screen-off clears it'])}
</div>
<div class="glass" style="margin-top:22px;padding:28px 34px;display:flex;gap:30px;align-items:center">
<h3 style="white-space:nowrap">If the guard is switched off</h3>
<p>Browsers and guarded apps are covered at once, the rest after one minute. Calls, messages, banks and Settings stay open.</p></div>""")


def bar(a, b, color, label="", text="#0B0C0E"):
    return f'<div style="position:absolute;left:{a/24*100}%;width:{(b-a)/24*100}%;top:0;bottom:0;border-radius:30px;background:{color};color:{text};font-weight:500;font-size:18px;display:flex;align-items:center;justify-content:center;white-space:nowrap">{label}</div>'


def row(name, bars):
    return f"""<div style="display:flex;align-items:center;margin-top:22px"><div style="width:230px;font-weight:500;font-size:22px">{name}</div>
<div class="glass" style="flex:1;height:42px;border-radius:30px;box-shadow:none">{bars}</div></div>"""


G = "linear-gradient(90deg,#F6D9A2,#E8A15A)"
F = "#F4F5F6"
S = "rgba(255,255,255,.20)"
ticks = "".join(f'<span style="position:absolute;left:{h/24*100}%;transform:translateX(-50%)">{h:02d}</span>' for h in range(0, 25, 3))
day = room(f"""<h2>One day, on India time.</h2>
<div style="margin-top:28px">
{row('Food apps', bar(0,5,G,'closed'))}
{row('Instagram and X', bar(0,5,G,'closed')+bar(5,23,S,'metered','#E6E8EB')+bar(23,24,G))}
{row('Food orders', bar(0,24,S,'3 a week, then a written reason','#E6E8EB'))}
{row('Adult sites', bar(0,24,F,'all day'))}
{row('Own settings pages', bar(0,6,S,'locked','#E6E8EB')+bar(23,24,S))}
<div style="position:relative;margin:16px 0 0 230px;height:24px;font-size:17px;color:#6F747C">{ticks}</div></div>""")


def gate(title, big, text):
    return f"""<div class="glass" style="width:262px;height:310px;padding:30px 26px">
<h3 style="font-size:23px">{title}</h3>
<div style="font-weight:300;font-size:58px;letter-spacing:-.02em;margin-top:30px;color:#FFE9C2">{big}</div>
<p style="margin-top:14px;font-size:19px">{text}</p></div>"""


proof = room(f"""<h2>Four gates before a release.</h2>
<div class="sub" style="margin-top:14px">A blocker that breaks quietly is worse than none at all.</div>
<div style="display:flex;justify-content:space-between;margin-top:48px">
{gate('Logic tests','118','Run off the phone, on the rules that decide.')}{arrow}
{gate('Automatic build','CI','Tests and a debug build on every push to main.')}{arrow}
{gate('Virtual phone','API 30','Real APK, stand-in apps, walked through by hand.')}{arrow}
{gate('Signed file','Hash','A SHA-256 checksum published with the release.')}
</div>""")

PAGES = {"hero": hero, "rise": rise, "layers": layers, "day": day, "proof": proof}

if __name__ == "__main__":
    with sync_playwright() as p:
        br = p.chromium.launch()
        pg = br.new_page(viewport={"width": W, "height": 800}, device_scale_factor=1.5)
        for name, body in PAGES.items():
            pg.set_content(f"<style>{CSS}</style>{body}", wait_until="load")
            pg.evaluate("document.fonts.ready")
            png = pg.locator(".room").screenshot(omit_background=True)
            out = HERE / f"{name}.webp"
            Image.open(io.BytesIO(png)).save(out, quality=92, method=6)
            print(name, out.stat().st_size)
        br.close()
