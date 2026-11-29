package controller.category.rest;

import controller.Controller;
import domain.Category;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import service.CategoryManager;
import service.exception.MethodNotAllowedException;

public class ListCategoryRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("GET")) {
            List<Category> categoryList = CategoryManager.getInstance().findCategories();

            List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
            for (Category category : categoryList) {
                result.add(CategoryResponse.toMap(category));
            }

            request.setAttribute("result", result);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
