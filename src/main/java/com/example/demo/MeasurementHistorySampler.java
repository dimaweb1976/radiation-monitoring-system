package com.example.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

final class MeasurementHistorySampler {
    private static final int MAX_POINTS = 1000;
    private static final int WINDOWS = MAX_POINTS / 4;

    private MeasurementHistorySampler() {}

    static List<Measurement> sample(List<Measurement> chronological) {
        if (chronological.size() <= MAX_POINTS) return chronological;

        TreeSet<Integer> selected = new TreeSet<>();
        selected.add(0);
        selected.add(chronological.size() - 1);
        for (int window = 0; window < WINDOWS; window++) {
            int start = (int) ((long) window * chronological.size() / WINDOWS);
            int end = (int) ((long) (window + 1) * chronological.size() / WINDOWS);
            int min = start;
            int max = start;
            for (int index = start + 1; index < end; index++) {
                if (chronological.get(index).getValue().compareTo(chronological.get(min).getValue()) < 0) min = index;
                if (chronological.get(index).getValue().compareTo(chronological.get(max).getValue()) > 0) max = index;
            }
            selected.add(start);
            selected.add(min);
            selected.add(max);
            selected.add(end - 1);
        }
        List<Measurement> result = new ArrayList<>(selected.size());
        for (int index : selected) result.add(chronological.get(index));
        return result;
    }
}
