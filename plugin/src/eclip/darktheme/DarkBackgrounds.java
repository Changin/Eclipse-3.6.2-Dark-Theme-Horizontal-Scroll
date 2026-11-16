package eclip.darktheme;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.swt.graphics.RGB;

/**
 * Dark counterparts of light background colours that plugins and frameworks give
 * table and tree cells and the controls in them: white for cells that can be edited, grey for
 * read-only ones, yellow for required fields, pink for errors and so on.
 *
 * <p>The lightness is turned around onto the dark scale (CIE L*): white becomes the dark
 * background the colour is shown on, light grey a little lighter, darker greys lighter still,
 * so cells that differed still differ, in the same order of emphasis as on the light theme.
 * The hue is kept with a moderate chroma, so yellow stays yellowish and pink reddish. The
 * result is at most L* 22 above that background, which keeps light text on it readable
 * (4.5:1 and more); dark backgrounds are left as they are.</p>
 */
final class DarkBackgrounds {

	/** Backgrounds up to this relative luminance count as dark already (as in ReadableColors). */
	static final double DARK = 0.18;
	/** How much of the distance from white is kept, in L*. */
	private static final double SPREAD = 0.75;
	/** Extra lightness for coloured backgrounds (per unit of chroma, up to 40), so their hue shows. */
	private static final double TINT = 0.1;
	/** Upper bound of the result above the base, in L*. */
	private static final double MAX_ABOVE = 22;
	private static final double MAX_CHROMA = 30;
	private static final int MAX_CACHE = 4096;

	private final Map cache = new HashMap(); // Long(colour, base) -> Integer rgb or -1

	/**
	 * Dark counterpart of {@code bg} on a control whose own (dark) background is {@code base},
	 * or null when bg is dark already (or base is not dark).
	 */
	RGB dark(RGB bg, RGB base) {
		Long key = new Long(((long) pack(bg) << 24) | pack(base));
		Integer cached = (Integer) cache.get(key);
		if (cached == null) {
			RGB d = compute(bg, base);
			cached = new Integer(d == null ? -1 : pack(d));
			if (cache.size() >= MAX_CACHE) {
				cache.clear();
			}
			cache.put(key, cached);
		}
		int p = cached.intValue();
		return p == -1 ? null : new RGB((p >> 16) & 0xFF, (p >> 8) & 0xFF, p & 0xFF);
	}

	static RGB compute(RGB bg, RGB base) {
		if (ReadableColors.luminance(bg) <= DARK || ReadableColors.luminance(base) > DARK) {
			return null;
		}
		double[] lab = lab(bg);
		double baseL = lab(base)[0];
		double chroma = Math.sqrt(lab[1] * lab[1] + lab[2] * lab[2]);
		if (chroma < 2 && lab[0] > 99) {
			return new RGB(base.red, base.green, base.blue); // white: the control's own background
		}
		double l = baseL + (100 - lab[0]) * SPREAD + Math.min(chroma, 40) * TINT;
		l = Math.min(l, baseL + MAX_ABOVE);
		if (chroma < 2) {
			return gray(l);
		}
		double k = Math.min(chroma * 0.9, MAX_CHROMA) / chroma;
		double a = lab[1] * k, b = lab[2] * k;
		for (int i = 0; i < 40; i++) {
			RGB c = rgb(l, a, b);
			if (c != null) {
				return c;
			}
			a *= 0.9; // outside the sRGB range: less chroma
			b *= 0.9;
		}
		return gray(l);
	}

	/* ------------------------------------------------------------------ CIE L*a*b* (D65) */

	private static double[] lab(RGB c) {
		double r = linear(c.red), g = linear(c.green), b = linear(c.blue);
		double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
		double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
		double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
		double fx = f(x), fy = f(y), fz = f(z);
		return new double[] { 116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz) };
	}

	/** sRGB colour for L*a*b*, or null when it lies outside the sRGB range. */
	private static RGB rgb(double l, double a, double b) {
		double fy = (l + 16) / 116, fx = fy + a / 500, fz = fy - b / 200;
		double x = 0.95047 * fInverse(fx), y = fInverse(fy), z = 1.08883 * fInverse(fz);
		int r = encode(3.2406 * x - 1.5372 * y - 0.4986 * z);
		int g = encode(-0.9689 * x + 1.8758 * y + 0.0415 * z);
		int bl = encode(0.0557 * x - 0.2040 * y + 1.0570 * z);
		if (r < -1 || g < -1 || bl < -1 || r > 256 || g > 256 || bl > 256) {
			return null; // (one step of rounding error is accepted)
		}
		return new RGB(clamp(r), clamp(g), clamp(bl));
	}

	private static RGB gray(double l) {
		int v = Math.max(0, Math.min(255, encode(fInverse((l + 16) / 116))));
		return new RGB(v, v, v);
	}

	private static double f(double t) {
		return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
	}

	private static double fInverse(double t) {
		double t3 = t * t * t;
		return t3 > 216.0 / 24389 ? t3 : (116 * t - 16) / (24389.0 / 27);
	}

	private static double linear(int v) {
		double s = v / 255.0;
		return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
	}

	/** Linear light to an sRGB channel 0..255 (may be outside that range). */
	private static int encode(double v) {
		double s = v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
		return (int) Math.round(s * 255);
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	private static int pack(RGB c) {
		return (c.red << 16) | (c.green << 8) | c.blue;
	}
}
