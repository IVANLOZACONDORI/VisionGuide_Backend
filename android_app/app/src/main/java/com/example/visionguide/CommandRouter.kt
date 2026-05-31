package com.example.visionguide.core

import com.example.visionguide.model.UserIntent

class CommandRouter {

    fun resolve(text: String): UserIntent {
        val t = text.lowercase().trim()

        return when {
            isCallMom(t) -> UserIntent.CALL_MOM
            isCallDad(t) -> UserIntent.CALL_DAD
            isCallBrother(t) -> UserIntent.CALL_BROTHER
            isCallHospital(t) -> UserIntent.CALL_HOSPITAL
            isCallPolice(t) -> UserIntent.CALL_POLICE
            isEmergencyHelp(t) -> UserIntent.CALL_DEFAULT_EMERGENCY

            t.contains("hora") -> UserIntent.ASK_TIME

            t.contains("dónde estoy") ||
                    t.contains("donde estoy") ||
                    t.contains("ubicación") ||
                    t.contains("ubicacion") -> UserIntent.ASK_LOCATION

            t.contains("clima") ||
                    t.contains("tiempo") ||
                    t.contains("cómo está el clima") ||
                    t.contains("como esta el clima") -> UserIntent.ASK_WEATHER

            t.contains("qué tengo delante") ||
                    t.contains("que tengo delante") ||
                    t.contains("qué hay delante") ||
                    t.contains("que hay delante") ||
                    t.contains("delante de mí") ||
                    t.contains("delante de mi") -> UserIntent.ASK_WHAT_IS_AHEAD

            t.contains("puedo avanzar") ||
                    t.contains("puedo caminar") ||
                    t.contains("es seguro avanzar") ||
                    t.contains("me puedo mover") -> UserIntent.ASK_CAN_I_MOVE

            t.contains("busca una puerta") ||
                    t.contains("dónde está la puerta") ||
                    t.contains("donde esta la puerta") ||
                    t.contains("encuentra la puerta") -> UserIntent.ASK_FIND_DOOR

            t.contains("lee el cartel") ||
                    t.contains("lee el texto") ||
                    t.contains("qué dice") ||
                    t.contains("que dice") -> UserIntent.ASK_READ_SIGN

            t.contains("descríbeme la escena") ||
                    t.contains("describe la escena") ||
                    t.contains("descríbeme") ||
                    t.contains("explica el entorno") -> UserIntent.ASK_DESCRIBE_SCENE

            t.contains("qué ves") ||
                    t.contains("que ves") ||
                    t.contains("mira") ||
                    t.contains("escanea") -> UserIntent.ASK_SCENE

            t.contains("activar") ||
                    t.contains("empieza") ||
                    t.contains("inicia") ||
                    t.contains("modo automático") ||
                    t.contains("modo automatico") -> UserIntent.START_ASSISTANT

            t.contains("detener") ||
                    t.contains("parar") ||
                    t.contains("apagar") ||
                    t.contains("cállate") ||
                    t.contains("callate") -> UserIntent.STOP_ASSISTANT

            t.contains("guardar escena") ||
                    t.contains("guarda la escena") ||
                    t.contains("graba la escena") ||
                    t.contains("guardar imagen") ||
                    t.contains("toma una foto") ||
                    t.contains("captura") -> UserIntent.SAVE_SCENE

            t.contains("ayuda") ||
                    t.contains("qué puedo decir") ||
                    t.contains("que puedo decir") -> UserIntent.ASK_HELP

            else -> UserIntent.ASK_GENERAL_AI
        }
    }

    private fun wantsToCall(t: String): Boolean {
        return t.contains("llama") ||
                t.contains("llamar") ||
                t.contains("marca") ||
                t.contains("marcar") ||
                t.contains("comunícame") ||
                t.contains("comunicate") ||
                t.contains("comunícate")
    }

    private fun isCallMom(t: String): Boolean {
        return wantsToCall(t) && (
                t.contains("mamá") || t.contains("mama") ||
                        t.contains("madre") || t.contains("mi mami")
                )
    }

    private fun isCallDad(t: String): Boolean {
        return wantsToCall(t) && (
                t.contains("papá") || t.contains("papa") ||
                        t.contains("padre") || t.contains("mi papi")
                )
    }

    private fun isCallBrother(t: String): Boolean {
        return wantsToCall(t) && (
                t.contains("hermano") || t.contains("hermana") ||
                        t.contains("mi bro")
                )
    }

    private fun isCallHospital(t: String): Boolean {
        return wantsToCall(t) && (
                t.contains("hospital") || t.contains("seguro") ||
                        t.contains("ambulancia") || t.contains("médico") ||
                        t.contains("medico") || t.contains("doctor")
                )
    }

    private fun isCallPolice(t: String): Boolean {
        return (wantsToCall(t) && (t.contains("policía") || t.contains("policia") || t.contains("patrulla"))) ||
                t.contains("me están robando") ||
                t.contains("me estan robando") ||
                t.contains("asalto") ||
                t.contains("ladrón") ||
                t.contains("ladron")
    }

    private fun isEmergencyHelp(t: String): Boolean {
        return t.contains("auxilio") ||
                t.contains("emergencia") ||
                t.contains("accidente") ||
                t.contains("me caí") ||
                t.contains("me cai") ||
                t.contains("estoy herido") ||
                t.contains("estoy herida") ||
                t.contains("necesito ayuda urgente")
    }
}
