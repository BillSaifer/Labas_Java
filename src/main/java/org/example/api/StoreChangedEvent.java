package org.example.api;
import org.springframework.context.ApplicationEvent;

public class StoreChangedEvent extends ApplicationEvent {
    public StoreChangedEvent(Object source) {
        super(source);
    }
}