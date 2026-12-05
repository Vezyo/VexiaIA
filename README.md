# VexiaIA

Application Android native qui héberge l’interface Vexia et propose une écoute continue activable/désactivable avec le mot de réveil « Vexia ».

## Ouvrir et lancer l’application

1. Ouvre ce dépôt dans Android Studio (version récente avec Android SDK 35).
2. Accepte la synchronisation Gradle et installe l’application sur un téléphone Android.
3. Dans Vexia, ouvre les réglages et renseigne une clé API Groq si tu veux utiliser les réponses IA. La clé est conservée dans le stockage local de l’application.
4. Active « Écoute “Vexia” » et accepte l’autorisation du microphone. L’application affiche une notification tant que l’écoute est active. Désactive le bouton pour arrêter l’écoute.

## Limites à connaître

- La première activation doit être faite par l’utilisateur, application au premier plan, et le microphone doit être autorisé. Android exige cette autorisation et une notification pour un service microphone en arrière-plan.
- La reconnaissance vocale est fournie par le service de reconnaissance installé sur le téléphone. Elle peut nécessiter Internet, ne pas être disponible hors ligne ou varier selon le fabricant. Cette application ne garantit donc pas une écoute hors ligne ni un coût nul du fournisseur vocal.
- Les réponses IA utilisent Groq, avec une clé personnelle et les limites/conditions de son offre. « Gratuit » dépend de ces services externes et n’est pas garanti à vie. Sans clé, l’interface et la détection locale du minuteur restent utilisables.
- Toute voix peut prononcer le mot de réveil. N’utilise pas la reconnaissance vocale pour autoriser des actions sensibles. Vexia ne réalise pas d’appels ni d’actions Android.
- Le service tourne tant qu’Android le permet et que l’utilisateur le laisse activé. Les réglages d’économie de batterie du fabricant peuvent l’arrêter.

## Confidentialité

La transcription vocale est effectuée par le service Android configuré sur le téléphone. Les demandes envoyées à l’IA et la clé sont transmises à l’adresse API choisie. Ne partage pas ta clé. Tu peux arrêter le microphone avec le bouton dans l’application ou la notification Android.

## Construction

Le projet utilise Gradle et Android Gradle Plugin. Android Studio peut générer les fichiers locaux manquants de Gradle lors de la première ouverture. Aucun service payant ni secret n’est intégré au dépôt.
