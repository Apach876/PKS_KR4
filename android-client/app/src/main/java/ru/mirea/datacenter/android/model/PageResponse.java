package ru.mirea.datacenter.android.model;

import java.util.ArrayList;
import java.util.List;

public class PageResponse<T> {
    public List<T> content = new ArrayList<>();
    public long totalElements;
    public int totalPages;
    public int number;
    public int size;
}
