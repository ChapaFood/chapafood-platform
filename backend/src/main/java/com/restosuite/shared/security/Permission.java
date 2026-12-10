package com.restosuite.shared.security;

public enum Permission {
    TENANT_READ("Consultar datos del restaurante actual"),
    USERS_READ("Listar usuarios del restaurante"),
    USERS_MANAGE("Crear, activar/desactivar usuarios y revocar sesiones"),
    ROLES_READ("Consultar roles y permisos del restaurante"),
    ROLES_MANAGE("Crear y configurar roles personalizados del restaurante"),
    DEVICES_MANAGE("Autorizar o revocar dispositivos fijos de operación"),
    AUDIT_READ("Consultar bitácora inmutable de auditoría"),
    APPROVALS_DECIDE("Aprobar o rechazar cortesías, anulaciones y ajustes críticos"),
    REPORTS_READ("Consultar reportes gerenciales y métricas"),
    POS_OPERATE("Operar caja, turnos y cobros"),
    INVOICING_EMIT("Emitir comprobantes electrónicos SUNAT"),
    ORDERS_TAKE("Tomar y enviar pedidos/comandas"),
    INVENTORY_MANAGE("Gestionar insumos, recetas y stock");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
