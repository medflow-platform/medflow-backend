package com.medflow.stockservice.service;

import com.medflow.stockservice.entity.RequestItem;
import java.util.List;

public interface RequestItemService {
    RequestItem create(RequestItem item);
    List<RequestItem> getAll();
}
