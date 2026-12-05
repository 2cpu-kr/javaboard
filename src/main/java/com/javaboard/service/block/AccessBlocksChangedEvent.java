package com.javaboard.service.block;

/** Published when an administrator adds, changes or removes a block, so the cached list is read again. */
public record AccessBlocksChangedEvent() {
}
