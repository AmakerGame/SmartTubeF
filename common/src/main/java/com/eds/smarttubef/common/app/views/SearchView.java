package com.eds.smarttubef.common.app.views;

import com.eds.smarttubef.common.app.models.data.VideoGroup;
import com.eds.smarttubef.common.app.models.search.MediaServiceSearchTagProvider;
import com.eds.smarttubef.common.app.models.search.vineyard.Tag;

public interface SearchView {
    void updateSearch(VideoGroup group);
    void clearSearch();
    void clearSearchTags();
    void removeSearchTag(Tag tag);
    void setTagsProvider(MediaServiceSearchTagProvider provider);
    void showProgressBar(boolean show);
    void startSearch(String searchText);
    String getSearchText();
    void startVoiceRecognition();
    void finishReally();
}
