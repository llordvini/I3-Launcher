package ohi.andre.consolelauncher.tuils;

import android.app.Activity;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Created by francescoandreuzzi on 14/05/2017.
 */

public class Assist {

    // For more information, see https://code.google.com/p/android/issues/detail?id=5497
    // To use this class, simply invoke assistActivity() on an Activity that already has its content view set.

    public static void assistActivity (Activity activity) {
        new Assist(activity);
    }

    private View mChildOfContent;
    private int usableHeightPrevious, rootHeightPrevious;

    private Assist(Activity activity) {
        FrameLayout content = (FrameLayout) activity.findViewById(android.R.id.content);
        mChildOfContent = content.getChildAt(0);
        mChildOfContent.getViewTreeObserver().addOnGlobalLayoutListener(this::possiblyResizeChildOfContent);
    }

    private void possiblyResizeChildOfContent() {
        Rect r = new Rect();
        mChildOfContent.getWindowVisibleDisplayFrame(r);
        int usableHeight = r.bottom - r.top;
        int rootHeight = mChildOfContent.getRootView().getHeight();

        // ao girar, a altura da janela muda mesmo que a area visivel ja tenha sido lida
        if (usableHeight == usableHeightPrevious && rootHeight == rootHeightPrevious) return;
        usableHeightPrevious = usableHeight;
        rootHeightPrevious = rootHeight;

        // teclado aberto: encolhe; fechado: acompanha a janela (sem fixar altura em pixels)
        boolean keyboard = rootHeight - usableHeight > rootHeight / 4;
        ViewGroup.LayoutParams params = mChildOfContent.getLayoutParams();
        int[] location = new int[2];
        mChildOfContent.getLocationOnScreen(location);
        // do topo do conteudo (abaixo da camera, se houver) ate o topo do teclado
        params.height = keyboard ? r.bottom - location[1] : ViewGroup.LayoutParams.MATCH_PARENT;
        mChildOfContent.setLayoutParams(params);
    }

}
