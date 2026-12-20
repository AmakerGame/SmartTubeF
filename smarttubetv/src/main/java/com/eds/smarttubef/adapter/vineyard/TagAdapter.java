package com.eds.smarttubef.adapter.vineyard;

import android.content.Context;

import androidx.leanback.widget.Presenter;
import com.eds.smarttubef.common.app.models.search.vineyard.Tag;
import com.eds.smarttubef.presenter.vineyard.TagPresenter;

import java.util.ArrayList;
import java.util.List;

public class TagAdapter extends PaginationAdapter {

    public TagAdapter(Context context, String tag) {
        super(context, new TagPresenter(), tag);
    }

    public TagAdapter(Context context, Presenter presenter, String tag) {
        super(context, presenter, tag);
    }

    @Override
    public void addAllItems(List<?> items) {
        addPosts(items);
    }

    @Override
    public List<?> getAllItems() {
        List<Object> itemList = getItems();
        ArrayList<Tag> tags = new ArrayList<>();
        for (int i = 0; i < itemList.size(); i++) {
            Object object = itemList.get(i);
            if (object instanceof Tag) tags.add((Tag) object);
        }
        return tags;
    }
}
