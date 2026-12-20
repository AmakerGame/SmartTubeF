package com.eds.smarttubef.ui.browse.interfaces;

import com.eds.smarttubef.common.app.models.data.Video;
import com.eds.smarttubef.common.app.models.data.VideoGroup;

public interface VideoSection extends Section {
    void update(VideoGroup group);
    int getPosition();
    void setPosition(int index);
    void selectItem(Video item);
}
