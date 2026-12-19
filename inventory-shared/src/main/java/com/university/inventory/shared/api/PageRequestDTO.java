
package com.university.inventory.shared.api;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;

    @Builder.Default
    private String sortBy = "createdAt";

    @Builder.Default
    private String sortDirection = "desc";

    public int getPage() {
        return Math.max(0, page);
    }

    public int getSize() {
        return Math.min(Math.max(1, size), 100);
    }
}
