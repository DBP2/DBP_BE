package service;

import domain.Category;
import java.sql.SQLException;
import java.util.List;
import persistence.dao.CategoryDAO;

public class CategoryManager {
    private static CategoryManager categoryMan = new CategoryManager();
    private CategoryDAO categoryDAO;

    private CategoryManager() {
        try {
            categoryDAO = new CategoryDAO();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static CategoryManager getInstance() {
        return categoryMan;
    }

    public List<Category> findCategories() throws SQLException {
        return categoryDAO.findAll();
    }
}
