from PIL import Image, ImageOps, ImageFilter
import sys
src, out, x, y, w, h, scale = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4]), int(sys.argv[5]), int(sys.argv[6]), float(sys.argv[7])
im = Image.open(src).convert("L")
im = im.crop((x, y, x+w, y+h))
im = ImageOps.autocontrast(im, cutoff=2)
nw, nh = int(w*scale), int(h*scale)
im = im.resize((nw, nh), Image.LANCZOS)
im = im.filter(ImageFilter.UnsharpMask(radius=1.2, percent=160, threshold=2))
im.save(out)
print("WROTE", out, im.size)
