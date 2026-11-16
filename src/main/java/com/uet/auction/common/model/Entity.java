package com.uet.auction.common.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public abstract class Entity{
    private final String id;
    protected final LocalDateTime createTime;

    public Entity() {
        this.id = UUID.randomUUID().toString();
        this.createTime = LocalDateTime.now();
    }

    public Entity(String id) {
        this.id = id;
        this.createTime = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public abstract void printInfo();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Entity entity = (Entity) o;
        return Objects.equals(id, entity.id);
    }
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}