package com.progressrail.lts.events.ms.support;


import lombok.*;

import java.util.UUID;

@Builder
@Getter
@Setter
@AllArgsConstructor
public class ShoppingTypeSummary {
    private String shoppingTypeCode;
    private UUID eventUUID;
}
