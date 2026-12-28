package com.filecombine.service;

public record CombineResult(String content, int processedCount, int binaryOrSkippedCount) {
}