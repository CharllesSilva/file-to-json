package com.charlles.file_to_json.service.extractor;

public interface KeyExtractor<T, K> {
    K extractKey(T item);
}