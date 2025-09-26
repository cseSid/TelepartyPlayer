package com.sid.telepartyplayer.model;

import androidx.annotation.NonNull;
import androidx.media3.common.Tracks;

public class VideoTrack {
    public final int groupIndex;
    public final int trackIndex;
    public final int width;
    public final int height;
    public final String label;
    public final Tracks.Group trackGroup;

    public VideoTrack(
            int groupIndex,
            int trackIndex,
            int width,
            int height,
            String label,
            Tracks.Group trackGroup
    ) {
        this.groupIndex = groupIndex;
        this.trackIndex = trackIndex;
        this.width = width;
        this.height = height;
        this.label = label;
        this.trackGroup = trackGroup;
    }

    @NonNull
    @Override
    public String toString() {
        return label + " (" + width + "x" + height + ")";
    }
}
