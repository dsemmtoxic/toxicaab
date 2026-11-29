package com.toxic.search;

import java.util.EnumSet;

final class OpeningLoad {
    enum Step { APP, SUPPORTERS, AVAILABILITY, PHOTOS, SAVED_STATE }

    private final EnumSet<Step> required;
    private final EnumSet<Step> completed = EnumSet.noneOf(Step.class);
    private boolean deadlineReached;

    OpeningLoad() {
        this(false);
    }

    OpeningLoad(boolean restoring) {
        required = restoring ? EnumSet.of(Step.SAVED_STATE, Step.APP)
                : EnumSet.of(Step.APP, Step.SUPPORTERS, Step.AVAILABILITY, Step.PHOTOS);
    }

    void finish(Step step) { if (required.contains(step)) completed.add(step); }
    int percent() { return 100 * completed.size() / required.size(); }
    void reachDeadline() { deadlineReached = true; }
    boolean canOpenHome() {
        return completed.contains(Step.APP) && (percent() == 100 || deadlineReached);
    }
}
