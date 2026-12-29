# Install Yavka on an iPhone with SideStore

SideStore is a free app that installs other apps from a file and renews them on the iPhone. You need a computer for the setup, but not every week.

> The iPhone version is still being made. For now it only has the cover identity screen.

## What you need

- An iPhone on iOS 15 or later. Yavka itself needs iOS 16.
- A Windows PC or a Mac, and a USB cable. 32-bit Windows, and Windows 10 on Arm, do not work.
- A free Apple account. It does not have to be the one the iPhone uses.
- The Yavka `.ipa` file. In this repository, open **Actions**, choose the latest **iOS** run that passed, and download `Yavka-iphone-unsigned` under **Artifacts**. The repository is private, so ask Ahmad for the file if you cannot open it.

## 1. Prepare the computer

1. On Windows, install [iTunes from Apple](https://www.apple.com/itunes/download/win64).
2. Install [iloader](https://iloader.app), the tool that puts SideStore on the iPhone.

## 2. Prepare the iPhone

1. Install [WireGuard](https://apps.apple.com/app/wireguard/id1441195209) from the App Store.
2. In Safari, download the [SideStore configuration file](https://github.com/SideStore/SideStore/releases/download/0.3.1/SideStore.conf).
3. In WireGuard, add a tunnel with **Create from file or archive**, choose that file and allow the VPN.

## 3. Install SideStore

1. Connect the iPhone by USB, unlock it and trust the computer.
2. Open iloader and sign in with your Apple account.
3. Select the iPhone, then **Install SideStore (Stable)**.
4. On the iPhone, open **Settings > General > VPN & Device Management**, tap your Apple account and trust it.
5. On iOS 16 or later, open **Settings > Privacy & Security**, turn on **Developer Mode** and let the iPhone restart.

## 4. Set up SideStore

1. Turn on the SideStore tunnel in WireGuard.
2. Open SideStore and allow local network access.
3. In SideStore, open **Settings > User Customizations**, turn on **EMProxy (WireGuard) Server**, tap **Restart Now** and open SideStore again.
4. Sign in with the same Apple account you used in iloader.
5. In **My Apps**, tap the **7 DAYS** counter next to SideStore. If it asks about a signing certificate, accept.

## 5. Install Yavka

1. Save the Yavka `.ipa` to the Files app. If it came as a `.zip`, tap it there first to unzip it.
2. With the WireGuard tunnel on, open **My Apps** in SideStore, tap **+** and choose the file.

## Keep it working

Apps signed with a free Apple account stop opening after 7 days unless they are renewed. SideStore tries to renew them in the background, but do not rely on it. About once a week:

1. Turn on the WireGuard tunnel.
2. Open SideStore, go to **My Apps** and tap the day counter next to Yavka.

If Yavka stops opening, renew it the same way. **Do not delete it**, or you may lose your progress. To update, install the new `.ipa` over the old one.

## Good to know

- A free Apple account allows 3 of these apps at a time, and SideStore is one of them.
- You may need the computer again if SideStore loses its pairing, for example after an iOS update or reset. In iloader, delete the stored pairing, trust the computer again, then use **Manage Pairing File** and **Place** next to SideStore.

SideStore is a separate project and its steps can change. If something looks different, follow the [official SideStore guide](https://docs.sidestore.io/docs/installation/prerequisites).
