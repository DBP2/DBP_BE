package controller.trade.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Report;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import service.TradeManager;
import service.exception.MethodNotAllowedException;

public class ReportRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        if (request.getMethod().equals("POST")) {
            String reporterId = UserSessionUtils.getCurrentUserId(request);
            Map<?, ?> body = JsonUtils.readBody(request, Map.class);

            String targetId = TradeResponse.toStr(body.get("targetId"));
            Long tradeId = TradeResponse.toLong(body.get("tradeId"));
            String reportType = TradeResponse.toStr(body.get("type"));
            String reason = TradeResponse.toStr(body.get("reason"));

            Report report =
                    TradeManager.getInstance()
                            .createReport(reporterId, targetId, tradeId, reportType, reason);
            request.setAttribute("status", HttpServletResponse.SC_CREATED);
            request.setAttribute("result", TradeResponse.toReportMap(report));
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
