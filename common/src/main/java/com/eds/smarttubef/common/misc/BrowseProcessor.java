package com.eds.smarttubef.common.misc;

import com.eds.smarttubef.common.app.models.data.Video;
import com.eds.smarttubef.common.app.models.data.VideoGroup;

public interface BrowseProcessor {
    interface OnItemReady {
        void onItemReady(Video video);
    }
    void process(VideoGroup videoGroup);
    void dispose();
}
