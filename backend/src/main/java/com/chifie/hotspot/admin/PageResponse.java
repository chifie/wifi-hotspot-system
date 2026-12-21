package com.chifie.hotspot.admin;

import java.util.List;

/** One page of a long list. Pages are counted from 0. */
public record PageResponse<T>(List<T> items, int page, int size, long total) {
}
