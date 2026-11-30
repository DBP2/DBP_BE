package controller.trade.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.TradeManager;
import service.exception.MethodNotAllowedException;

public class CancelTradeRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        if (request.getMethod().equals("POST")) {
            String userId = UserSessionUtils.getCurrentUserId(request);
            Long tradeId = JsonUtils.parseId((String) request.getAttribute("tradeId"));

            TradeManager.getInstance().cancelTrade(tradeId, userId);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
