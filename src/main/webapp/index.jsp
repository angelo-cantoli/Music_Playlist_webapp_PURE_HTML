<%
  String loginPage = request.getContextPath() + "/GoToLoginPage";
  response.sendRedirect(loginPage);
%>