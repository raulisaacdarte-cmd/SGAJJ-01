const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PRES_UID = "pres_uid_001";
const PRES_EMAIL = "associacaodejovensjuristas@gmail.com";
const LUANDA_COORD_UID = "coord_luanda_002";
const BENGUELA_COORD_UID = "coord_benguela_003";
const MEMBER_LUANDA_UID = "member_luanda_004";
const CANDIDATE_UID = "cand_luanda_005";
const DIR_FIN_UID = "dir_fin_006";
const DIR_ETICA_UID = "dir_etica_007";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedBaseData() {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("provinces").doc("luanda").set({
      code: "LDA",
      name: "Luanda",
      coordinatorUid: LUANDA_COORD_UID,
      coordinatorName: "Dr. Carlos Luanda",
      activeMembersCount: 3,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("provinces").doc("benguela").set({
      code: "BGU",
      name: "Benguela",
      coordinatorUid: BENGUELA_COORD_UID,
      coordinatorName: "Dra. Ana Benguela",
      activeMembersCount: 1,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(PRES_UID).set({
      userId: PRES_UID,
      fullName: "Presidente Nacional AJJ",
      email: PRES_EMAIL,
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "PRESIDENTE",
      roleTitle: "Presidente da Associação",
      memberNumber: "AJJ-NAC-0001",
      category: "Direção Central",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(DIR_FIN_UID).set({
      userId: DIR_FIN_UID,
      fullName: "Diretor Finanças",
      email: "financas@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "DIRETOR_FINANCAS",
      roleTitle: "Diretor Nacional de Finanças e Tesouro",
      memberNumber: "AJJ-NAC-0002",
      category: "Direção Central",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(DIR_ETICA_UID).set({
      userId: DIR_ETICA_UID,
      fullName: "Diretor Ética",
      email: "etica@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "DIRETOR_ETICA",
      roleTitle: "Diretor Nacional de Fiscalização Ética",
      memberNumber: "AJJ-NAC-0003",
      category: "Direção Central",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(LUANDA_COORD_UID).set({
      userId: LUANDA_COORD_UID,
      fullName: "Dr. Carlos Luanda",
      email: "carlos@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "COORDENADOR_PROVINCIAL",
      roleTitle: "Coordenador Provincial de Luanda",
      memberNumber: "AJJ-LDA-0001",
      category: "Coordenação Provincial",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BENGUELA_COORD_UID).set({
      userId: BENGUELA_COORD_UID,
      fullName: "Dra. Ana Benguela",
      email: "ana@ajj.ao",
      provinceId: "benguela",
      provinceName: "Benguela",
      role: "COORDENADOR_PROVINCIAL",
      roleTitle: "Coordenadora Provincial de Benguela",
      memberNumber: "AJJ-BGU-0001",
      category: "Coordenação Provincial",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(MEMBER_LUANDA_UID).set({
      userId: MEMBER_LUANDA_UID,
      fullName: "Joao Jurista",
      email: "joao@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "ASSOCIADO",
      roleTitle: "Associado Efetivo",
      memberNumber: "AJJ-LDA-0010",
      category: "Associado Efetivo",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated requests are denied on all collections", async () => {
  await seedBaseData();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("provinces").get());
  await assertFails(unauth.collection("users").doc(MEMBER_LUANDA_UID).get());
  await assertFails(unauth.collection("applications").get());
  await assertFails(unauth.collection("financial_records").get());
  await assertFails(unauth.collection("articles").get());
  await assertFails(unauth.collection("settings").doc("institutional_config").get());
});

test("Self-registration blocks role escalation and spoofed Presidente email", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 1000);

  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: PRES_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      fullName: "Impostor",
      email: PRES_EMAIL,
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "PRESIDENTE",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    })
  );

  const candDb = testEnv.authenticatedContext(CANDIDATE_UID, {
    email: "cand@ajj.ao",
    email_verified: true,
  }).firestore();
  await assertFails(
    candDb.collection("users").doc(CANDIDATE_UID).set({
      userId: CANDIDATE_UID,
      fullName: "Candidato",
      email: "cand@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "ASSOCIADO",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    candDb.collection("users").doc(CANDIDATE_UID).set({
      userId: CANDIDATE_UID,
      fullName: "Candidato Novo",
      email: "cand@ajj.ao",
      provinceId: "luanda",
      provinceName: "Luanda",
      role: "CANDIDATO",
      status: "PENDENTE",
      createdAt: now,
      updatedAt: now,
    })
  );

  const memberDb = testEnv.authenticatedContext(MEMBER_LUANDA_UID).firestore();
  await assertSucceeds(
    memberDb.collection("users").doc(MEMBER_LUANDA_UID).update({
      phone: "+244923000111",
      whatsapp: "+244923000111",
      municipality: "Talatona",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    memberDb.collection("users").doc(MEMBER_LUANDA_UID).update({
      role: "PRESIDENTE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Applications workflow: candidate submission, provincial review, cross-province denial", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 2000);
  const candDb = testEnv.authenticatedContext(CANDIDATE_UID).firestore();
  const luandaCoordDb = testEnv.authenticatedContext(LUANDA_COORD_UID).firestore();
  const benguelaCoordDb = testEnv.authenticatedContext(BENGUELA_COORD_UID).firestore();

  // Must accept statutes to apply
  await assertFails(
    candDb.collection("applications").doc("app_bad").set({
      userId: CANDIDATE_UID,
      applicationNumber: "CAND-LDA-001",
      fullName: "Candidato Luanda",
      biNumber: "001234567LA041",
      email: "cand@ajj.ao",
      whatsapp: "+244922111222",
      provinceId: "luanda",
      provinceName: "Luanda",
      acceptedStatutes: false,
      status: "PENDENTE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    candDb.collection("applications").doc("app_lda_1").set({
      userId: CANDIDATE_UID,
      applicationNumber: "CAND-LDA-001",
      fullName: "Candidato Luanda",
      biNumber: "001234567LA041",
      email: "cand@ajj.ao",
      whatsapp: "+244922111222",
      provinceId: "luanda",
      provinceName: "Luanda",
      acceptedStatutes: true,
      status: "PENDENTE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Benguela coordinator CANNOT review or read Luanda application
  await assertFails(benguelaCoordDb.collection("applications").doc("app_lda_1").get());
  await assertFails(
    benguelaCoordDb.collection("applications").doc("app_lda_1").update({
      status: "REJEITADA",
      reviewedByUid: BENGUELA_COORD_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Luanda coordinator CAN approve Luanda application
  await assertSucceeds(
    luandaCoordDb.collection("applications").doc("app_lda_1").update({
      status: "APROVADA",
      reviewNotes: "Documentação conforme.",
      reviewedByUid: LUANDA_COORD_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Provincial isolation across users, financial records, and ethical cases", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("financial_records").doc("fin_bgu_1").set({
      scope: "PROVINCIAL",
      provinceId: "benguela",
      type: "RECEITA",
      category: "Quotas",
      description: "Quotas Benguela",
      amountKz: 25000,
      recordedByUid: BENGUELA_COORD_UID,
      recordedByName: "Dra. Ana Benguela",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("ethical_cases").doc("eth_bgu_1").set({
      scope: "PROVINCIAL",
      provinceId: "benguela",
      caseNumber: "ET-BGU-001",
      title: "Processo Ético Benguela",
      description: "Análise de conduta",
      confidentiality: "CONFIDENCIAL",
      status: "ABERTO",
      createdByUid: BENGUELA_COORD_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const luandaCoordDb = testEnv.authenticatedContext(LUANDA_COORD_UID).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_LUANDA_UID).firestore();
  const dirFinDb = testEnv.authenticatedContext(DIR_FIN_UID).firestore();
  const dirEticaDb = testEnv.authenticatedContext(DIR_ETICA_UID).firestore();

  await assertSucceeds(luandaCoordDb.collection("users").where("provinceId", "==", "luanda").get());
  await assertFails(luandaCoordDb.collection("users").doc(BENGUELA_COORD_UID).get());
  await assertFails(luandaCoordDb.collection("financial_records").doc("fin_bgu_1").get());
  await assertFails(luandaCoordDb.collection("ethical_cases").doc("eth_bgu_1").get());

  // Ordinary member cannot access financial records or ethical cases
  await assertFails(memberDb.collection("financial_records").doc("fin_bgu_1").get());
  await assertFails(memberDb.collection("ethical_cases").doc("eth_bgu_1").get());

  // National directors access their domain
  await assertSucceeds(dirFinDb.collection("financial_records").get());
  await assertSucceeds(dirEticaDb.collection("ethical_cases").get());
});

test("Separation of appointments: Coordinator cannot appoint Direção Central or Coordenador Provincial", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 1000);
  const luandaCoordDb = testEnv.authenticatedContext(LUANDA_COORD_UID).firestore();
  const presDb = testEnv.authenticatedContext(PRES_UID, {
    email: PRES_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    luandaCoordDb.collection("appointments").doc("appt_bad_1").set({
      category: "DIRECAO_CENTRAL",
      roleCode: "SECRETARIO_NACIONAL",
      roleTitle: "Secretário Nacional",
      provinceId: "luanda",
      nomineeUid: MEMBER_LUANDA_UID,
      nomineeName: "Joao Jurista",
      appointedByUid: LUANDA_COORD_UID,
      startDate: "2026-12-05",
      decreeNumber: "DESP-001/2026",
      termNumber: "TP-001/2026",
      status: "ATIVA",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    luandaCoordDb.collection("appointments").doc("appt_prov_1").set({
      category: "EQUIPA_PROVINCIAL",
      roleCode: "SECRETARIO_PROVINCIAL",
      roleTitle: "Secretário Provincial de Luanda",
      provinceId: "luanda",
      provinceName: "Luanda",
      nomineeUid: MEMBER_LUANDA_UID,
      nomineeName: "Joao Jurista",
      appointedByUid: LUANDA_COORD_UID,
      appointedByName: "Dr. Carlos Luanda",
      startDate: "2026-12-05",
      decreeNumber: "DESP-LDA-001/2026",
      termNumber: "TP-LDA-001/2026",
      status: "ATIVA",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    presDb.collection("appointments").doc("appt_pres_1").set({
      category: "DIRECAO_CENTRAL",
      roleCode: "DIRETOR_FINANCAS",
      roleTitle: "Diretor Nacional de Finanças e Tesouro",
      provinceId: "luanda",
      provinceName: "Luanda",
      nomineeUid: MEMBER_LUANDA_UID,
      nomineeName: "Joao Jurista",
      appointedByUid: PRES_UID,
      appointedByName: "Presidente Nacional AJJ",
      startDate: "2026-12-05",
      decreeNumber: "DESP-PRES-002/2026",
      termNumber: "TP-PRES-002/2026",
      status: "ATIVA",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Member cards: QR single-item validation succeeds while bulk scraping by non-leaders fails", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 2000);
  const luandaCoordDb = testEnv.authenticatedContext(LUANDA_COORD_UID).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_LUANDA_UID).firestore();

  await assertSucceeds(
    luandaCoordDb.collection("member_cards").doc("card_lda_1").set({
      userId: MEMBER_LUANDA_UID,
      memberNumber: "AJJ-LDA-0010",
      fullName: "Joao Jurista",
      provinceId: "luanda",
      provinceName: "Luanda",
      category: "Associado Efetivo",
      status: "ATIVO",
      validationCode: "QR-AJJ-LDA-0010",
      issuedDate: "2026-12-01",
      expiresDate: "2027-12-01",
      createdAt: now,
      updatedAt: now,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("member_cards").doc("card_bgu_1").set({
      userId: BENGUELA_COORD_UID,
      memberNumber: "AJJ-BGU-0001",
      fullName: "Dra. Ana Benguela",
      provinceId: "benguela",
      provinceName: "Benguela",
      category: "Coordenação Provincial",
      status: "ATIVO",
      validationCode: "QR-AJJ-BGU-0001",
      issuedDate: "2026-12-01",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Non-leader can validate 1 card via QR code
  await assertSucceeds(
    memberDb.collection("member_cards").where("validationCode", "==", "QR-AJJ-BGU-0001").limit(1).get()
  );

  // Non-leader CANNOT bulk list all cards
  await assertFails(memberDb.collection("member_cards").get());
});

test("Documents, Articles + Comments, Chat + Messages, Communications, Meetings + Attendance, Notifications & Settings", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 3000);
  const presDb = testEnv.authenticatedContext(PRES_UID, {
    email: PRES_EMAIL,
    email_verified: true,
  }).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_LUANDA_UID).firestore();
  const candDb = testEnv.authenticatedContext(CANDIDATE_UID).firestore();

  // Settings: Presidente writes, signed-in reads, non-Presidente cannot write
  await assertSucceeds(
    presDb.collection("settings").doc("institutional_config").set({
      motto: "Juntos em prol do bem maior",
      statutesVersion: "2026.1",
      monthlyQuotaKz: 5000,
      whatsappApiEnabled: false,
      updatedAt: now,
    })
  );
  await assertSucceeds(memberDb.collection("settings").doc("institutional_config").get());
  await assertFails(
    memberDb.collection("settings").doc("institutional_config").update({
      monthlyQuotaKz: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Documents: National & Luanda provincial docs visible to Luanda member; Benguela doc hidden
  await assertSucceeds(
    presDb.collection("documents").doc("doc_nac_1").set({
      docType: "DESPACHO_PRESIDENCIAL",
      scope: "NACIONAL",
      provinceId: "luanda",
      documentNumber: "DESP-001",
      validationCode: "VAL-001",
      title: "Despacho Inaugural",
      body: "Conteúdo oficial.",
      issuerUid: PRES_UID,
      issuerName: "Presidente Nacional AJJ",
      createdAt: now,
      updatedAt: now,
    })
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("documents").doc("doc_bgu_1").set({
      docType: "DESPACHO_PROVINCIAL",
      scope: "PROVINCIAL",
      provinceId: "benguela",
      documentNumber: "DESP-BGU-001",
      validationCode: "VAL-BGU-001",
      title: "Despacho Benguela",
      body: "Interno Benguela.",
      issuerUid: BENGUELA_COORD_UID,
      issuerName: "Dra. Ana Benguela",
      createdAt: now,
      updatedAt: now,
    });
  });
  await assertSucceeds(memberDb.collection("documents").where("scope", "==", "NACIONAL").get());
  await assertFails(memberDb.collection("documents").doc("doc_bgu_1").get());

  // Articles + Comments
  await assertSucceeds(
    presDb.collection("articles").doc("art_1").set({
      category: "ARTIGO",
      scope: "NACIONAL",
      provinceId: "luanda",
      title: "Ética na Advocacia Jovem",
      body: "Texto completo do artigo.",
      authorUid: PRES_UID,
      authorName: "Presidente Nacional AJJ",
      published: true,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(memberDb.collection("articles").where("published", "==", true).get());
  await assertSucceeds(
    memberDb.collection("articles").doc("art_1").collection("comments").doc("com_1").set({
      authorUid: MEMBER_LUANDA_UID,
      authorName: "Joao Jurista",
      provinceId: "luanda",
      text: "Excelente reflexão jurídica.",
      moderationStatus: "VISIVEL",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Chat groups + Messages (approved members can chat; candidate cannot)
  await assertSucceeds(
    presDb.collection("chat_groups").doc("grp_nac_1").set({
      name: "Fórum Nacional",
      scope: "NACIONAL",
      provinceId: "luanda",
      memberUids: [PRES_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(memberDb.collection("chat_groups").where("scope", "==", "NACIONAL").get());
  await assertSucceeds(
    memberDb.collection("chat_groups").doc("grp_nac_1").collection("messages").doc("msg_1").set({
      senderUid: MEMBER_LUANDA_UID,
      senderName: "Joao Jurista",
      provinceId: "luanda",
      text: "Saudações institucionais!",
      moderationStatus: "VISIVEL",
      reportedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(candDb.collection("chat_groups").doc("grp_nac_1").collection("messages").get());

  // Communications
  await assertSucceeds(
    presDb.collection("communications").doc("comm_1").set({
      scope: "NACIONAL",
      provinceId: "luanda",
      type: "COMUNICADO",
      title: "Circular Nacional",
      body: "Texto oficial.",
      senderUid: PRES_UID,
      senderName: "Presidente Nacional AJJ",
      whatsappStatus: "NAO_ENVIADO",
      readCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(memberDb.collection("communications").where("scope", "==", "NACIONAL").get());

  // Meetings + Attendance
  await assertSucceeds(
    presDb.collection("meetings").doc("meet_1").set({
      scope: "NACIONAL",
      provinceId: "luanda",
      title: "Assembleia Geral",
      agenda: "Ordem de trabalhos",
      dateTimeText: "2026-12-20 10:00",
      locationOrLink: "Sede Nacional / Luanda",
      organizerUid: PRES_UID,
      organizerName: "Presidente Nacional AJJ",
      status: "AGENDADA",
      confirmedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    memberDb.collection("meetings").doc("meet_1").collection("attendance").doc(MEMBER_LUANDA_UID).set({
      userId: MEMBER_LUANDA_UID,
      memberName: "Joao Jurista",
      provinceId: "luanda",
      status: "CONFIRMADA",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notifications
  await assertSucceeds(
    presDb.collection("notifications").doc("notif_1").set({
      userId: MEMBER_LUANDA_UID,
      provinceId: "luanda",
      title: "Convocatória",
      message: "Foi convocado para a Assembleia Geral.",
      category: "REUNIAO",
      readStatus: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    memberDb.collection("notifications").doc("notif_1").update({
      readStatus: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Audit logs are strictly append-only (update and delete always fail)", async () => {
  await seedBaseData();
  const now = new Date(Date.now() - 1000);
  const presDb = testEnv.authenticatedContext(PRES_UID, {
    email: PRES_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    presDb.collection("audit_logs").doc("log_1").set({
      actorUid: PRES_UID,
      actorName: "Presidente Nacional AJJ",
      actorRole: "PRESIDENTE",
      action: "NOMEACAO_REGISTADA",
      targetCollection: "appointments",
      targetId: "appt_pres_1",
      provinceId: "luanda",
      details: "Nomeação de Diretor Nacional de Finanças",
      createdAt: now,
    })
  );

  await assertFails(
    presDb.collection("audit_logs").doc("log_1").update({ details: "Adulterado" })
  );
  await assertFails(presDb.collection("audit_logs").doc("log_1").delete());
});
