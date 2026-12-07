/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.FileEntry;
import dev.nextgram.plugin.v1.capabilities.FileStat;
import dev.nextgram.plugin.v1.capabilities.FileUsage;

public interface Files {

    long MAX_QUOTA_BYTES = 20L * 1024 * 1024;
    long MAX_FILE_BYTES = 1024 * 1024;
    int MAX_LIST_LIMIT = 200;
    int MAX_PATH_LENGTH = 512;
    int MAX_DEPTH = 8;

    CompletableFuture<List<FileEntry>> list(String path, int offset, int limit);

    CompletableFuture<byte[]> read(String path);

    CompletableFuture<FileStat> write(String path, byte[] data);

    CompletableFuture<Void> delete(String path);

    CompletableFuture<FileStat> stat(String path);

    CompletableFuture<Void> mkdir(String path);

    CompletableFuture<FileUsage> usage();
}
