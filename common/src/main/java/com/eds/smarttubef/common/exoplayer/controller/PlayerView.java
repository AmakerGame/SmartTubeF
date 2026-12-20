package com.eds.smarttubef.common.exoplayer.controller;

import com.eds.smarttubef.common.app.models.data.Video;

public interface PlayerView {
    void setQualityInfo(String info);
    void setVideo(Video video);
}
