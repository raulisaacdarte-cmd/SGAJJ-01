package com.example.model

data class AngolaProvinceInfo(
    val id: String,
    val code: String,
    val name: String
)

object AngolaProvinces {
    val ALL: List<AngolaProvinceInfo> = listOf(
        AngolaProvinceInfo("bengo", "BGO", "Bengo"),
        AngolaProvinceInfo("benguela", "BGU", "Benguela"),
        AngolaProvinceInfo("bie", "BIE", "Bié"),
        AngolaProvinceInfo("cabinda", "CAB", "Cabinda"),
        AngolaProvinceInfo("cuando", "CDO", "Cuando"),
        AngolaProvinceInfo("cubango", "CBG", "Cubango"),
        AngolaProvinceInfo("cuanza_norte", "CNO", "Cuanza Norte"),
        AngolaProvinceInfo("cuanza_sul", "CSU", "Cuanza Sul"),
        AngolaProvinceInfo("cunene", "CUN", "Cunene"),
        AngolaProvinceInfo("huambo", "HMB", "Huambo"),
        AngolaProvinceInfo("huila", "HLA", "Huíla"),
        AngolaProvinceInfo("icolo_e_bengo", "ICB", "Icolo e Bengo"),
        AngolaProvinceInfo("luanda", "LDA", "Luanda"),
        AngolaProvinceInfo("lunda_norte", "LNO", "Lunda Norte"),
        AngolaProvinceInfo("lunda_sul", "LSU", "Lunda Sul"),
        AngolaProvinceInfo("malanje", "MAL", "Malanje"),
        AngolaProvinceInfo("moxico", "MOX", "Moxico"),
        AngolaProvinceInfo("moxico_leste", "MXL", "Moxico Leste"),
        AngolaProvinceInfo("namibe", "NAM", "Namibe"),
        AngolaProvinceInfo("uige", "UIG", "Uíge"),
        AngolaProvinceInfo("zaire", "ZAI", "Zaire")
    )

    fun findById(id: String): AngolaProvinceInfo? = ALL.firstOrNull { it.id == id }
}

enum class AjjRole(
    val code: String,
    val title: String,
    val scope: String
) {
    PRESIDENTE("PRESIDENTE", "Presidente da Associação", "NACIONAL"),
    SECRETARIO_NACIONAL("SECRETARIO_NACIONAL", "Secretário Nacional", "NACIONAL"),
    DIRETOR_COMUNICACAO("DIRETOR_COMUNICACAO", "Diretor Nacional de Comunicação e Imagem", "NACIONAL"),
    DIRETOR_ETICA("DIRETOR_ETICA", "Diretor Nacional de Fiscalização Ética", "NACIONAL"),
    DIRETOR_PLANEAMENTO("DIRETOR_PLANEAMENTO", "Diretor Nacional de Planeamento e Logística", "NACIONAL"),
    DIRETOR_FINANCAS("DIRETOR_FINANCAS", "Diretor Nacional de Finanças e Tesouro", "NACIONAL"),

    COORDENADOR_PROVINCIAL("COORDENADOR_PROVINCIAL", "Coordenador Provincial", "PROVINCIAL"),
    SECRETARIO_PROVINCIAL("SECRETARIO_PROVINCIAL", "Secretário Provincial", "PROVINCIAL"),
    SEC_PROV_COMUNICACAO("SEC_PROV_COMUNICACAO", "Secretário Provincial para Comunicação e Imagem", "PROVINCIAL"),
    SEC_PROV_ETICA("SEC_PROV_ETICA", "Secretário Provincial para Fiscalização Ética", "PROVINCIAL"),
    SEC_PROV_FINANCAS("SEC_PROV_FINANCAS", "Secretário Provincial para Finanças e Tesouro", "PROVINCIAL"),
    SEC_PROV_PLANEAMENTO("SEC_PROV_PLANEAMENTO", "Secretário Provincial para Planeamento e Logística", "PROVINCIAL"),

    ASSOCIADO("ASSOCIADO", "Associado Efetivo", "MEMBRO"),
    CANDIDATO("CANDIDATO", "Candidato em Análise", "CANDIDATO");

    val isNationalLeader: Boolean
        get() = scope == "NACIONAL"

    val isProvincialLeader: Boolean
        get() = scope == "PROVINCIAL"

    val isCentralDirectorOption: Boolean
        get() = this in listOf(
            SECRETARIO_NACIONAL,
            DIRETOR_COMUNICACAO,
            DIRETOR_ETICA,
            DIRETOR_PLANEAMENTO,
            DIRETOR_FINANCAS
        )

    val isProvincialTeamOption: Boolean
        get() = this in listOf(
            SECRETARIO_PROVINCIAL,
            SEC_PROV_COMUNICACAO,
            SEC_PROV_ETICA,
            SEC_PROV_FINANCAS,
            SEC_PROV_PLANEAMENTO
        )

    val isApprovedMember: Boolean
        get() = this != CANDIDATO

    companion object {
        fun fromCode(raw: String): AjjRole =
            entries.firstOrNull { it.code == raw } ?: CANDIDATO

        val centralDirectors: List<AjjRole>
            get() = entries.filter { it.isCentralDirectorOption }

        val provincialTeamRoles: List<AjjRole>
            get() = entries.filter { it.isProvincialTeamOption }
    }
}
