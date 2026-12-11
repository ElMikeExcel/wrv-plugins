package com.winkreyes.tapdetails;

import java.util.List;

/** Plain-main unit tests for the pure DetailFlow state machine (no JUnit dep). */
public final class DetailFlowTest {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("PASS " + name); }
        else { fail++; System.out.println("FAIL " + name); }
    }
    public static void main(String[] args) {
        List<TapEntry> es = List.of(
            new TapEntry("a", "Apple", "detail a"),
            new TapEntry("b", "Book", "detail b"));

        DetailFlow f = new DetailFlow(es);
        check("starts LIST", f.state() == DetailFlow.State.LIST);
        f.tap(1);
        check("tap entry -> DETAIL b", f.state() == DetailFlow.State.DETAIL && "b".equals(f.detailEntry().id()));
        check("no selection on first tap", f.selectedId() == null);
        f.tap(1); // Back
        check("Back -> LIST", f.state() == DetailFlow.State.LIST && f.detailEntry() == null);
        f.tap(0);
        check("tap entry -> DETAIL a", f.state() == DetailFlow.State.DETAIL && "a".equals(f.detailEntry().id()));
        f.tap(0); // Select
        check("Select -> SELECTED a", f.state() == DetailFlow.State.SELECTED && "a".equals(f.selectedId()));
        f.tap(0);
        check("terminal ignores taps", f.state() == DetailFlow.State.SELECTED);

        DetailFlow g = new DetailFlow(es);
        g.tap(0); g.close();
        check("close on detail -> CLOSED, no selection", g.state() == DetailFlow.State.CLOSED && g.selectedId() == null);

        DetailFlow h = new DetailFlow(es);
        h.close();
        check("close on list -> CLOSED", h.state() == DetailFlow.State.CLOSED);

        DetailFlow i = new DetailFlow(es);
        i.tap(99);
        check("out-of-range tap -> CLOSED, no selection", i.state() == DetailFlow.State.CLOSED && i.selectedId() == null);

        DetailFlow j = new DetailFlow(es);
        j.tap(0); j.tap(7);
        check("bad detail button -> CLOSED, no selection", j.state() == DetailFlow.State.CLOSED && j.selectedId() == null);

        boolean threw = false;
        try { new DetailFlow(List.of()); } catch (IllegalArgumentException e) { threw = true; }
        check("empty entries rejected", threw);

        check("null detail normalised to empty", new TapEntry("x", "X", null).detail().isEmpty());

        System.out.println("RESULT pass=" + pass + " fail=" + fail);
        if (fail > 0) System.exit(1);
    }
}
