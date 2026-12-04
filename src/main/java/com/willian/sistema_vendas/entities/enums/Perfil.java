package com.willian.sistema_vendas.entities.enums;

/**
 * Perfis de acesso da API.
 * ADMIN: gerencia usuários e produtos e enxerga todas as vendas.
 * VENDEDOR: consulta produtos e registra/gerencia apenas as próprias vendas.
 */
public enum Perfil {
	ADMIN,
	VENDEDOR
}
