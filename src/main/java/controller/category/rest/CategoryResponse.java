package controller.category.rest;

import controller.JsonUtils;
import domain.Category;
import java.util.LinkedHashMap;
import java.util.Map;

public class CategoryResponse {

    public static Map<String, Object> toMap(Category category) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();

        map.put("id", JsonUtils.toId(category.getCategoryId()));
        map.put("name", category.getName());
        map.put("college", category.getCollege());
        map.put("grade", category.getGrade());
        map.put("classification", category.getClassification());

        return map;
    }
}
