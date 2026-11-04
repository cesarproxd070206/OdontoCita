<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="field" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="options" required="true" type="java.util.List" %>
<%@ attribute name="selected" type="java.lang.Object" %>
<%@ attribute name="mandatory" required="true" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<div>
    <label class="form-label" for="<c:out value='${field}'/>"><c:out value='${label}'/> <c:if test="${mandatory}"><span class="cita-required" aria-hidden="true">*</span></c:if></label>
    <select class="form-select" id="<c:out value='${field}'/>" name="<c:out value='${field}'/>" ${mandatory ? 'required' : ''}>
        <option value="">${mandatory ? 'Selecciona una opción' : 'Todos'}</option>
        <c:forEach var="option" items="${options}">
            <option value="<c:out value='${option.id}'/>" ${selected eq option.id ? 'selected' : ''}><c:out value='${option.apellidos}'/>, <c:out value='${option.nombres}'/><c:if test="${field eq 'paciente'}"> · <c:out value='${option.dni}'/></c:if></option>
        </c:forEach>
    </select>
</div>
