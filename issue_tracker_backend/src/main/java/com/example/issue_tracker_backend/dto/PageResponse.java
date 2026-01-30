package com.example.issue_tracker_backend.dto;

import java.util.List;

public record PageResponse<T>(List<T> items, long total, int page, int size) {
}
