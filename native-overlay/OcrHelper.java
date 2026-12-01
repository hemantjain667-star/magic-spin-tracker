package com.hemantjain.magicspintracker; import android.graphics.Bitmap; import
android.graphics.Canvas; import android.graphics.Color; import
com.google.mlkit.vision.text.Text; import java.util.ArrayList; import
java.util.Collections; import java.util.List; public class OcrHelper { public
static final int COL_NONE = 0, COL_RED = 1, COL_BLK = 2, COL_GRN = 3; public
static boolean isRed(int n) { for (int r : new
int[]{1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36}) if (r == n) return
true; return false; } public static String cTag(int c) { if (c == COL_RED)
return new String(new char[]{'R','E','D'}); if (c == COL_BLK) return new
String(new char[]{'B','L','K'}); if (c == COL_GRN) return new String(new
char[]{'G','R','N'}); return new String(new char[]{'-','-','-'}); } public
static int badgeCol(Bitmap b) { int w = b.getWidth(), h = b.getHeight(), r = 0,
g = 0, k = 0, t = 0; int st = Math.max(1, Math.min(w, h) / 20); float[] hsv =
new float[3]; int x0 = (w * 16) / 100, x1 = w - x0, y0 = (h * 20) / 100, y1 = h
- y0; if (x1 <= x0) { x0 = 0; x1 = w; } if (y1 <= y0) { y0 = 0; y1 = h; } int
maxBright = 0; for (int y = y0; y < y1; y += st) { for (int x = x0; x < x1; x +=
st) { int c = b.getPixel(x, y); int mn = Math.min(Color.red(c),
Math.min(Color.green(c), Color.blue(c))); if (mn > maxBright) maxBright = mn; }
} int digitSkip = Math.max(90, (maxBright * 78) / 100); for (int y = y0; y < y1;
y += st) { for (int x = x0; x < x1; x += st) { int c = b.getPixel(x, y); int cr
= Color.red(c), cg = Color.green(c), cb = Color.blue(c); if (Math.min(cr,
Math.min(cg, cb)) > digitSkip) continue; Color.RGBToHSV(cr, cg, cb, hsv); t++;
boolean isGrn = (hsv[0] >= 75f && hsv[0] <= 178f && hsv[1] >= 0.22f && hsv[2]
>= 0.08f) || (cg > cr + 14 && cg > cb + 8 && cg > 35); if (isGrn) g++; else if
((hsv[0] <= 24f || hsv[0] >= 332f) && hsv[1] >= 0.28f && hsv[2] >= 0.09f) r++;
else if ((hsv[2] <= 0.40f && hsv[1] <= 0.50f) || (hsv[2] <= 0.68f && hsv[1]
<= 0.24f)) k++; } } if (t < 6) return COL_NONE; int rp = r * 100 / t, gp = g
* 100 / t, kp = k * 100 / t; if (gp >= 30 && gp > rp) return COL_GRN; if (rp
>= 22 && rp >= gp) return COL_RED; if (kp >= 26) return COL_BLK; return
COL_NONE; } private static Integer extractDigits0to36(String raw) { if (raw ==
null) return null; StringBuilder sb = new StringBuilder(); for (int i = 0; i <
raw.length(); i++) { char ch = raw.charAt(i); if (ch <= ' ') continue; if (ch ==
':' || ch == '.' || ch == ',' || ch == '$' || ch == '%' || ch == 'x' || ch ==
'X') return null; if (ch == 'O' || ch == 'o' || ch == 'D' || ch == 'Q') ch =
'0'; else if (ch == 'I' || ch == 'l' || ch == '|' || ch == '!' || ch == 'i' ||
ch == ']' || ch == '[') ch = '1'; else if (ch == 'Z' || ch == 'z') ch = '2';
else if (ch == 'S' || ch == 's') ch = '5'; else if (ch == 'G' || ch == 'b') ch =
'6'; else if (ch == 'B') ch = '8'; if (ch < '0' || ch > '9') return null;
sb.append(ch); if (sb.length() > 2) return null; } if (sb.length() == 0) return
null; if (sb.length() == 2 && sb.charAt(0) == '0') return null; int v =
Integer.parseInt(sb.toString()); return (v >= 0 && v <= 36) ? v : null; } public
static Bitmap cleanLeftSlot(Bitmap s, boolean[] hints) { int sw = Math.max(1,
s.getWidth()), sh = Math.max(1, s.getHeight()); float sc = Math.max(3.0f,
Math.min(5.0f, 200f / Math.max(1, sh))); int tw = Math.min(340, Math.round(sw *
sc)), th = Math.min(240, Math.round(sh * sc)); Bitmap up =
Bitmap.createScaledBitmap(s, tw, th, true); int[] px = new int[tw * th];
up.getPixels(px, 0, tw, 0, 0, tw, th); up.recycle(); int rx = Math.max(6, (tw
* 12) / 100), ry = Math.max(6, (th * 14) / 100); int fgMax = 0, bgLowSum = 0,
bgLowCnt = 0; for (int y = ry; y < th - ry; y += 2) { for (int x = rx; x < tw -
rx; x += 2) { int c = px[y * tw + x]; int mn = Math.min(Color.red(c),
Math.min(Color.green(c), Color.blue(c))); if (mn > fgMax) fgMax = mn; } } int
bgCut = Math.max(40, (fgMax * 72) / 100); for (int y = ry; y < th - ry; y += 2)
{ for (int x = rx; x < tw - rx; x += 2) { int c = px[y * tw + x]; int mn =
Math.min(Color.red(c), Math.min(Color.green(c), Color.blue(c))); if (mn < bgCut)
{ bgLowSum += mn; bgLowCnt++; } } } int bgMin = bgLowCnt > 0 ? (bgLowSum /
bgLowCnt) : 25; int contrast = fgMax - bgMin; int thresh = (contrast >= 32) ?
(bgMin + (contrast * 52) / 100) : Math.max(85, fgMax - 18); boolean[] ink = new
boolean[tw * th]; for (int i = 0; i < px.length; i++) { int c = px[i]; ink[i] =
Math.min(Color.red(c), Math.min(Color.green(c), Color.blue(c))) >= thresh; }
boolean[] eraseRow = new boolean[th]; for (int y = 0; y < th; y++) { int cnt
= 0; for (int x = 0; x < tw; x++) if (ink[y * tw + x]) cnt++; if (cnt * 100 / tw
>= 52) { for (int dy = -4; dy <= 4; dy++) { int ny = y + dy; if (ny >= 0 && ny <
th) eraseRow[ny] = true; } } } boolean[] eraseCol = new boolean[tw]; int edgeLim
= (tw * 24) / 100; for (int x = 0; x < tw; x++) { if (x > edgeLim && x < tw -
edgeLim) continue; int cnt = 0; for (int y = 0; y < th; y++) if (ink[y * tw +
x]) cnt++; if (cnt * 100 / th >= 48) { for (int dx = -4; dx <= 4; dx++) { int nx
= x + dx; if (nx >= 0 && nx < tw) eraseCol[nx] = true; } } } int minX = tw, maxX
= -1, minY = th, maxY = -1, darkCnt = 0; for (int y = 0; y < th; y++) { for (int
x = 0; x < tw; x++) { boolean rim = (x < rx || x >= tw - rx || y < ry || y >= th
- ry); if (ink[y * tw + x] && !rim && !eraseRow[y] && !eraseCol[x]) { px[y * tw
+ x] = Color.BLACK; darkCnt++; if (x < minX) minX = x; if (x > maxX) maxX = x;
if (y < minY) minY = y; if (y > maxY) maxY = y; } else { px[y * tw + x] =
Color.WHITE; } } } if (darkCnt >= 100) { hints[1] = true; int dw = maxX - minX
+ 1, dh = maxY - minY + 1; if (dh >= th / 4 && dw >= 5 && dw <= Math.round(dh
* 0.50f)) hints[0] = true; } Bitmap bw = Bitmap.createBitmap(tw, th,
Bitmap.Config.ARGB_8888); bw.setPixels(px, 0, tw, 0, 0, tw, th); int pad = 42;
Bitmap out = Bitmap.createBitmap(tw + pad * 2, th + pad * 2,
Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(out);
cv.drawColor(Color.WHITE); cv.drawBitmap(bw, pad, pad, null); bw.recycle();
return out; } public static Bitmap zoomBoostLeftSlot(Bitmap s) { int sw =
Math.max(1, s.getWidth()), sh = Math.max(1, s.getHeight()); int mx = Math.max(2,
(sw * 12) / 100), my = Math.max(2, (sh * 14) / 100); int iw = Math.max(4, sw -
mx * 2), ih = Math.max(4, sh - my * 2); Bitmap inner = Bitmap.createBitmap(s,
Math.min(mx, sw - 4), Math.min(my, sh - 4), iw, ih); float sc = Math.max(3.0f,
Math.min(4.8f, 190f / Math.max(1, ih))); int tw = Math.min(340, Math.round(iw *
sc)), th = Math.min(220, Math.round(ih * sc)); Bitmap up =
Bitmap.createScaledBitmap(inner, tw, th, true); int bg = inner.getPixel(iw / 4,
ih / 4); inner.recycle(); int[] px = new int[tw * th]; up.getPixels(px, 0,
tw, 0, 0, tw, th); int maxV = 1; for (int i = 0; i < px.length; i += 4) { int c
= px[i]; int m = Math.max(Color.red(c), Math.max(Color.green(c),
Color.blue(c))); if (m > maxV) maxV = m; } if (maxV < 190) { float gain = 235f /
maxV; for (int i = 0; i < px.length; i++) { int c = px[i]; px[i] =
Color.rgb(Math.min(255, Math.round(Color.red(c) * gain)), Math.min(255,
Math.round(Color.green(c) * gain)), Math.min(255, Math.round(Color.blue(c) *
gain))); } up.setPixels(px, 0, tw, 0, 0, tw, th); bg = px[0]; } Bitmap out =
Bitmap.createBitmap(tw + 56, th + 56, Bitmap.Config.ARGB_8888); Canvas cv = new
Canvas(out); cv.drawColor(bg); cv.drawBitmap(up, 28, 28, null); up.recycle();
return out; } public static Integer parseLeftSlot(String raw, int col) { if (raw
== null || col == COL_NONE) return null; if (col == COL_GRN) { Integer g =
extractDigits0to36(raw); return (g != null && g == 0) ? 0 : null; } Integer v =
extractDigits0to36(raw); if (v == null) return null; if (v == 0) return (col ==
COL_RED) ? null : 0; if (col == COL_RED && !isRed(v)) return null; if (col ==
COL_BLK && isRed(v)) return null; return v; } public static Bitmap
cleanRightHistory(Bitmap strip) { int sw = Math.max(1, strip.getWidth()), sh =
Math.max(1, strip.getHeight()); float sc = Math.max(2.0f, Math.min(3.4f, 110f /
Math.max(1, sh))); int tw = Math.min(720, Math.round(sw * sc)), th =
Math.min(160, Math.round(sh * sc)); Bitmap up = Bitmap.createScaledBitmap(strip,
tw, th, true); int[] px = new int[tw * th]; up.getPixels(px, 0, tw, 0, 0, tw,
th); up.recycle(); int topCut = Math.max(2, (th * 10) / 100); int peakMin = 0,
peakMax = 0, solidColorRun = 0, maxColorRun = 0; int midY = th / 2; for (int x
= 0; x < tw; x++) { int c = px[midY * tw + x]; int r = Color.red(c), g =
Color.green(c), b = Color.blue(c); boolean isSolidBg = (r > g + 40 && r > b + 40
&& r > 80) || (g > r + 22 && g > b + 12 && g > 60); if (isSolidBg) { if
(++solidColorRun > maxColorRun) maxColorRun = solidColorRun; } else
solidColorRun = 0; } boolean solidPillUi = maxColorRun >= 12; for (int y =
topCut; y < th - topCut; y += 2) { for (int x = 0; x < tw; x += 2) { int c =
px[y * tw + x]; int r = Color.red(c), g = Color.green(c), b = Color.blue(c); int
mn = Math.min(r, Math.min(g, b)), mx = Math.max(r, Math.max(g, b)); if (mn >
peakMin) peakMin = mn; if (mx > peakMax) peakMax = mx; } } int minThresh =
Math.max(65, Math.min(170, (peakMin * 54) / 100)); int maxThresh = Math.max(36,
Math.min(92, (peakMax * 36) / 100)); for (int y = 0; y < th; y++) { for (int x
= 0; x < tw; x++) { int c = px[y * tw + x]; int r = Color.red(c), g =
Color.green(c), b = Color.blue(c); boolean isDigit = solidPillUi ? (Math.min(r,
Math.min(g, b)) >= minThresh) : (Math.max(r, Math.max(g, b)) >= maxThresh); px[y
* tw + x] = (y >= topCut && y < th - topCut && isDigit) ? Color.BLACK :
Color.WHITE; } } Bitmap bw = Bitmap.createBitmap(tw, th,
Bitmap.Config.ARGB_8888); bw.setPixels(px, 0, tw, 0, 0, tw, th); int pad = 26;
Bitmap out = Bitmap.createBitmap(tw + pad * 2, th + pad * 2,
Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(out);
cv.drawColor(Color.WHITE); cv.drawBitmap(bw, pad, pad, null); bw.recycle();
return out; } public static List parseRightHistory(Text visionText) {
List<Text.Element> elems = new ArrayList<>(); if (visionText != null) { for
(Text.TextBlock b : visionText.getTextBlocks()) { for (Text.Line l :
b.getLines()) elems.addAll(l.getElements()); } } Collections.sort(elems, (a, b)
-> { int ax = a.getBoundingBox() != null ? a.getBoundingBox().left : 0; int bx =
b.getBoundingBox() != null ? b.getBoundingBox().left : 0; return
Integer.compare(ax, bx); }); List nums = new ArrayList<>(); for (Text.Element el
: elems) { Integer v = extractDigits0to36(el.getText()); if (v != null)
nums.add(v); if (nums.size() >= 6) break; } return nums; } }
