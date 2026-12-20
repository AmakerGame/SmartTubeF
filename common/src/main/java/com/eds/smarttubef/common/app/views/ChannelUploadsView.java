package com.eds.smarttubef.common.app.views;

import com.eds.smarttubef.common.app.models.data.VideoGroup;

public interface ChannelUploadsView {
    void update(VideoGroup videoGroup);
    void showProgressBar(boolean show);
    void clear();
}
