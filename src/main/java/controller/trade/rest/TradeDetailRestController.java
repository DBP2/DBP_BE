package controller.trade.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Trade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.TradeManager;
import service.exception.MethodNotAllowedException;

public class TradeDetailRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        if (request.getMethod().equals("GET")) {
            String userId = UserSessionUtils.getCurrentUserId(request);
            Long tradeId = JsonUtils.parseId((String) request.getAttribute("tradeId"));

            Trade trade = TradeManager.getInstance().findTrade(tradeId, userId);
            request.setAttribute("result", TradeResponse.toTradeDetailMap(request, trade, userId));
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
