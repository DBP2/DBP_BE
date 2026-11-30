package controller.category.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import domain.Category;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CategoryResponseTest {

    @Test
    void categoryResponseContainsCategoryInformation() {
        Category category = new Category();
        category.setCategoryId(1L);
        category.setName("전필");
        category.setCollege("자연정보과학대학");
        category.setClassification("전필");

        Map<String, Object> map = CategoryResponse.toMap(category);

        assertEquals("1", map.get("id"));
        assertEquals("전필", map.get("name"));
        assertEquals("자연정보과학대학", map.get("college"));
        assertEquals("전필", map.get("classification"));
        assertNull(map.get("grade"));
        assertEquals(5, map.size());
    }
}
