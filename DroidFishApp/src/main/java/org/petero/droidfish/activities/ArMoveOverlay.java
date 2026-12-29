package org.petero.droidfish.activities;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import org.petero.droidfish.gamelogic.Move;
import java.util.Collections;
import java.util.List;

public final class ArMoveOverlay extends View {
    static final int FIRST = 0xff44f2ce, SECOND = 0xffffbc43;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path head = new Path();
    private ArBoardGeometry board;
    private boolean flipped;
    private List<Move> moves = Collections.emptyList();

    public ArMoveOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void track(ArBoardGeometry geometry, boolean reversed) {
        board = geometry;
        flipped = reversed;
        invalidate();
    }

    void show(List<Move> candidates) {
        moves = candidates;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        ArBoardGeometry outline = board != null ? board : ArBoardGeometry.guide(getWidth(), getHeight());
        paint.setStyle(Paint.Style.STROKE);
        float density = getResources().getDisplayMetrics().density;
        float right = outline.left + outline.width, bottom = outline.top + outline.height;
        if (board == null) {
            paint.setColor(0x65000000);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, getWidth(), outline.top, paint);
            canvas.drawRect(0, bottom, getWidth(), getHeight(), paint);
            canvas.drawRect(0, outline.top, outline.left, bottom, paint);
            canvas.drawRect(right, outline.top, getWidth(), bottom, paint);
            paint.setStyle(Paint.Style.STROKE);
        }
        paint.setStrokeWidth(density);
        paint.setColor(board == null ? 0x99ffffff : 0x8044f2ce);
        canvas.drawRect(outline.left, outline.top, right, bottom, paint);
        paint.setStrokeWidth(3 * density);
        paint.setColor(board == null ? Color.WHITE : FIRST);
        float arm = Math.min(22 * density, outline.width / 12);
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? outline.left : right;
            float y = i < 2 ? outline.top : bottom;
            canvas.drawLine(x, y, x + (i % 2 == 0 ? arm : -arm), y, paint);
            canvas.drawLine(x, y, x, y + (i < 2 ? arm : -arm), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        if (board == null || moves.isEmpty())
            return;
        float unit = Math.min(board.width, board.height) / 8;
        for (int i = moves.size() - 1; i >= 0; --i) {
            Move m = moves.get(i);
            float x = board.x(m.from, flipped), y = board.y(m.from, flipped);
            float dx = board.x(m.to, flipped) - x, dy = board.y(m.to, flipped) - y;
            float len = (float) Math.hypot(dx, dy);
            int color = i == 0 ? FIRST : SECOND;
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate((float) Math.toDegrees(Math.atan2(dy, dx)));
            float shift = moves.size() == 2 && moves.get(0).from == moves.get(1).from
                    ? (i == 0 ? -.13f : .13f) * unit : 0;
            canvas.translate(0, shift);
            head.reset();
            head.moveTo(len, 0);
            head.lineTo(len - .38f * unit, -.22f * unit);
            head.lineTo(len - .38f * unit, .22f * unit);
            head.close();
            DashPathEffect dash = i == 0 ? null :
                    new DashPathEffect(new float[]{unit * .23f, unit * .18f}, 0);
            for (int pass = 0; pass < 2; pass++) {
                paint.setColor(pass == 0 ? Color.BLACK : color);
                paint.setStrokeWidth(unit * (pass == 0 ? .17f : .10f));
                paint.setPathEffect(dash);
                canvas.drawLine(0, 0, len - .30f * unit, 0, paint);
                paint.setPathEffect(null);
                paint.setStyle(pass == 0 ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL);
                paint.setStrokeWidth(unit * .06f);
                canvas.drawPath(head, paint);
                canvas.drawCircle(0, 0, .105f * unit, paint);
            }
            canvas.restore();
        }
        for (int i = 0; i < moves.size(); i++) {
            Move m = moves.get(i);
            float x = board.x(m.to, flipped), y = board.y(m.to, flipped);
            if (moves.size() == 2 && moves.get(0).to == moves.get(1).to)
                x += unit * (i == 0 ? -.23f : .23f);
            y -= .26f * unit;
            paint.setColor(Color.BLACK);
            canvas.drawCircle(x, y, .22f * unit, paint);
            paint.setColor(i == 0 ? FIRST : SECOND);
            paint.setTextSize(.32f * unit);
            canvas.drawText(i == 0 ? "1" : "2", x, y + .11f * unit, paint);
        }
    }
}
