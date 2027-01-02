package org.petero.droidfish.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.Pair;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.petero.droidfish.R;
import org.petero.droidfish.gamelogic.GameTree;
import org.petero.droidfish.gamelogic.GameTree.Node;

import java.util.Collections;
import java.util.List;

/** Horizontal notation for the active variation. The full annotated PGN remains available. */
public final class MoveHistory extends RecyclerView.Adapter<MoveHistory.Cell> {
    public interface Listener { void select(Node node); }

    private final RecyclerView strip;
    private final LinearLayoutManager layout;
    private final Listener listener;
    private final View.OnLongClickListener menu;
    private List<Node> moves = Collections.emptyList();
    private int selected = -1;
    private int firstPly;
    private boolean localized;
    private Typeface pieces;
    private float size = 15;

    public MoveHistory(RecyclerView strip, Listener listener, View.OnLongClickListener menu) {
        this.strip = strip;
        this.listener = listener;
        this.menu = menu;
        layout = new LinearLayoutManager(strip.getContext(), RecyclerView.HORIZONTAL, false);
        strip.setLayoutManager(layout);
        strip.setItemAnimator(null);
        strip.setAdapter(this);
        strip.setOnLongClickListener(menu);
    }

    public void setNotation(boolean localized, Typeface pieces, float size) {
        this.localized = localized;
        this.pieces = pieces;
        this.size = Math.max(15, size);
        notifyDataSetChanged();
    }

    public String update(GameTree tree, boolean follow) {
        Pair<List<Node>, Integer> line = tree.getMoveList();
        moves = line.first;
        selected = line.second - 1;
        firstPly = 2 * tree.startPos.fullMoveCounter + (tree.startPos.whiteMove ? 0 : 1);
        notifyDataSetChanged();
        if (follow) revealCurrent();
        return selected < 0 ? strip.getResources().getString(R.string.history_start)
                : number(selected) + " " + san(selected);
    }

    public boolean canRedo() { return selected + 1 < moves.size(); }

    public void revealCurrent() {
        int index = Math.max(0, selected);
        if (index == 0 || index < layout.findFirstCompletelyVisibleItemPosition()
                || index > layout.findLastCompletelyVisibleItemPosition())
            layout.scrollToPositionWithOffset(index, index == 0 ? 0 : strip.getWidth() / 3);
    }

    private String number(int index) {
        int ply = firstPly + index;
        return Integer.toString(ply / 2) + (ply % 2 == 0 ? "." : "\u2026");
    }

    private String san(int index) {
        Node node = moves.get(index);
        return node.notation(localized) + (node.nag == 0 ? "" : Node.nagStr(node.nag));
    }

    @Override public int getItemCount() { return Math.max(1, moves.size()); }

    @Override public Cell onCreateViewHolder(ViewGroup parent, int viewType) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        row.setOnLongClickListener(menu);
        return new Cell(row);
    }

    @Override public void onBindViewHolder(Cell cell, int index) {
        boolean empty = moves.isEmpty();
        boolean active = index == selected;
        boolean numbered = !empty && (index == 0 || (firstPly + index) % 2 == 0);
        cell.number.setVisibility(numbered ? View.VISIBLE : View.GONE);
        if (numbered) cell.number.setText(number(index));
        TextView move = cell.move;
        move.setTextSize(size);
        move.setTypeface(pieces, active ? Typeface.BOLD : Typeface.NORMAL);
        move.setText(empty ? move.getResources().getString(R.string.history_empty) : san(index));
        move.setTextColor(ContextCompat.getColor(move.getContext(), active ? R.color.md_theme_primary :
                empty ? R.color.md_theme_onSurfaceVariant : R.color.md_theme_onSurface));
        move.setSelected(active);
        move.setContentDescription(empty ? null : number(index) + " " + move.getText());
        move.setOnLongClickListener(menu);
        move.setOnClickListener(v -> {
            int position = cell.getAdapterPosition();
            if (position != RecyclerView.NO_POSITION && position < moves.size())
                listener.select(moves.get(position));
        });
        move.setClickable(!empty);
    }

    static final class Cell extends RecyclerView.ViewHolder {
        final TextView number, move;

        Cell(LinearLayout row) {
            super(row);
            Context context = row.getContext();
            float dp = context.getResources().getDisplayMetrics().density;
            number = new TextView(context);
            number.setTextSize(13);
            number.setTextColor(ContextCompat.getColor(context, R.color.md_theme_onSurfaceVariant));
            number.setPadding(Math.round(8 * dp), 0, Math.round(2 * dp), 0);
            number.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(number);
            move = new TextView(context);
            move.setGravity(Gravity.CENTER);
            move.setSingleLine();
            move.setMinWidth(Math.round(48 * dp));
            move.setPadding(Math.round(6 * dp), 0, Math.round(6 * dp), 0);
            move.setBackgroundResource(R.drawable.history_move);
            row.addView(move, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }
}
