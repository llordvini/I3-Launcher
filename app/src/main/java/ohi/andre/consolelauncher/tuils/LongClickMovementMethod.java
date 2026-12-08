package ohi.andre.consolelauncher.tuils;

import android.text.Layout;
import android.text.Spannable;
import android.text.method.LinkMovementMethod;
import android.text.method.MovementMethod;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.TextView;

/**
 * Created by francescoandreuzzi on 17/11/2017.
 *
 * Single tap: runs the click action of the span under the finger.
 * Long press: runs the long click action of the span (e.g. app commands); on plain text and
 * on notifications it opens a dialog where the text can be selected and copied.
 */

public class LongClickMovementMethod extends LinkMovementMethod {

    private int longClickDuration;
    private float downX, downY;
    private int touchSlop = 16;

    private abstract class WasActivatedRunnable implements Runnable {

        public boolean wasActivated = false;

        @Override
        public void run() {
            wasActivated = true;
        }
    };

    private WasActivatedRunnable runnable;

    private void cancel(TextView widget) {
        if (runnable != null) {
            widget.removeCallbacks(runnable);
            runnable = null;
        }
    }

    @Override
    public boolean onTouchEvent(final TextView widget, final Spannable buffer, MotionEvent event) {
        int action = event.getAction();

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_CANCEL) {
            int x = (int) event.getX();
            int y = (int) event.getY();

            x -= widget.getTotalPaddingLeft();
            y -= widget.getTotalPaddingTop();

            x += widget.getScrollX();
            y += widget.getScrollY();

            Layout layout = widget.getLayout();
            if (layout == null) return true;

            final int line = layout.getLineForVertical(y);
            final int off = layout.getOffsetForHorizontal(line, x);

            final LongClickableSpan[] link = buffer.getSpans(off, off, LongClickableSpan.class);

            if (action == MotionEvent.ACTION_UP) {
                if (runnable != null) {
//                    long press already handled: do nothing
                    if (!runnable.wasActivated) {
//                        single click
                        widget.removeCallbacks(runnable);
                        if (link.length > 0) link[0].onClick(widget);
                    }

                    runnable = null;
                }
            } else if (action == MotionEvent.ACTION_DOWN) {
                cancel(widget);

                downX = event.getX();
                downY = event.getY();
                touchSlop = ViewConfiguration.get(widget.getContext()).getScaledTouchSlop();

                final LongClickableSpan span = link.length > 0 ? link[0] : null;

                if (span == null || span.isNotification()) {
//                    plain text or notification: select and copy
                    runnable = new WasActivatedRunnable() {
                        @Override
                        public void run() {
                            super.run();
                            showCopy(widget, buffer, off, span);
                        }
                    };
                } else {
                    runnable = new WasActivatedRunnable() {
                        @Override
                        public void run() {
                            super.run();
                            span.onLongClick(widget);
                        }
                    };
                }

                widget.postDelayed(runnable, longClickDuration > 0 ? longClickDuration : 700);
            } else if (action == MotionEvent.ACTION_CANCEL) {
//                the parent started scrolling
                cancel(widget);
            } else {
//                action move: a drag is not a click or a long press
                if (Math.abs(event.getX() - downX) > touchSlop || Math.abs(event.getY() - downY) > touchSlop) {
                    cancel(widget);
                }
            }

            return true;
        }

        return super.onTouchEvent(widget, buffer, event);
    }

    private static void showCopy(TextView widget, Spannable buffer, int off, LongClickableSpan span) {
        try {
            String text;

            if (span != null) {
//                notification: its whole text
                int start = buffer.getSpanStart(span);
                int end = buffer.getSpanEnd(span);
                if (start < 0 || end > buffer.length() || start >= end) return;

                text = buffer.subSequence(start, end).toString();
            } else {
//                plain text: the block between blank lines
                text = CopyDialog.paragraphAt(buffer.toString(), off);
            }

            CopyDialog.show(widget.getContext(), text);
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    private static LongClickMovementMethod sInstance;
    public static MovementMethod getInstance(int longClickDuration) {
        if (sInstance == null) {
            sInstance = new LongClickMovementMethod();
            sInstance.longClickDuration = longClickDuration;
        }

        return sInstance;
    }

}
