package eclip.ssverify;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.jface.viewers.IDecoration;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ILightweightLabelDecorator;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * TEST ONLY (never shipped). Colours file names by prefix through a lightweight
 * label decorator, the way other plugins mark files in the navigators.
 */
public class ColorDecorator implements ILightweightLabelDecorator {

	private static final String[] PREFIX = { "Blue2", "Blue", "Navy", "Black", "Gray", "LightBlue" }; //$NON-NLS-1$
	private static final int[][] RGBS = {
		{ 0, 102, 204 }, { 0, 0, 255 }, { 0, 0, 128 }, { 0, 0, 0 }, { 128, 128, 128 }, { 120, 200, 255 } };
	private static Color[] colors;

	public void decorate(Object element, IDecoration decoration) {
		IResource r = null;
		if (element instanceof IResource) {
			r = (IResource) element;
		} else if (element instanceof IAdaptable) {
			r = (IResource) ((IAdaptable) element).getAdapter(IResource.class);
		}
		if (!(r instanceof IFile)) {
			return;
		}
		String n = r.getName();
		for (int i = 0; i < PREFIX.length; i++) {
			if (n.startsWith(PREFIX[i])) {
				decoration.setForegroundColor(color(i));
				return;
			}
		}
	}

	private static synchronized Color color(int i) {
		if (colors == null) {
			Display d = Display.getDefault();
			colors = new Color[RGBS.length];
			for (int k = 0; k < RGBS.length; k++) {
				colors[k] = new Color(d, RGBS[k][0], RGBS[k][1], RGBS[k][2]);
			}
		}
		return colors[i];
	}

	public void addListener(ILabelProviderListener listener) {
	}

	public void dispose() {
	}

	public boolean isLabelProperty(Object element, String property) {
		return false;
	}

	public void removeListener(ILabelProviderListener listener) {
	}
}
